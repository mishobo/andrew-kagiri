package com.school.service.academic;

import com.school.domain.academic.Exam;
import com.school.domain.academic.GradeBand;
import com.school.domain.academic.Mark;
import com.school.domain.academic.MarkSetting;
import com.school.domain.academic.Subject;
import com.school.domain.academic.SubjectAllocation;
import com.school.domain.core.Term;
import com.school.domain.student.Student;
import com.school.repository.academic.ExamRepository;
import com.school.repository.academic.GradeBandRepository;
import com.school.repository.academic.MarkRepository;
import com.school.repository.academic.MarkSettingRepository;
import com.school.repository.academic.SubjectAllocationRepository;
import com.school.repository.academic.SubjectRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AcademicService {

    public record StatusRow(Subject subject, long entered, long expected) {
        public boolean complete() {
            return expected > 0 && entered >= expected;
        }
    }

    public record SubjectMean(Subject subject, BigDecimal mean, long count) {}

    public record StudentResult(Student student, Map<Long, BigDecimal> scores,
                                BigDecimal total, BigDecimal average, int rank) {}

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final GradeBandRepository gradeBandRepository;
    private final MarkSettingRepository markSettingRepository;
    private final SubjectAllocationRepository subjectAllocationRepository;
    private final MarkRepository markRepository;
    private final StudentRepository studentRepository;
    private final TermRepository termRepository;
    private final com.school.repository.core.SchoolClassRepository schoolClassRepository;
    private final com.school.repository.core.StreamRepository streamRepository;

    public AcademicService(SubjectRepository subjectRepository, ExamRepository examRepository,
                           GradeBandRepository gradeBandRepository, MarkSettingRepository markSettingRepository,
                           SubjectAllocationRepository subjectAllocationRepository, MarkRepository markRepository,
                           StudentRepository studentRepository, TermRepository termRepository,
                           com.school.repository.core.SchoolClassRepository schoolClassRepository,
                           com.school.repository.core.StreamRepository streamRepository) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.gradeBandRepository = gradeBandRepository;
        this.markSettingRepository = markSettingRepository;
        this.subjectAllocationRepository = subjectAllocationRepository;
        this.markRepository = markRepository;
        this.studentRepository = studentRepository;
        this.termRepository = termRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
    }

    @Transactional(readOnly = true)
    public Term currentTerm() {
        return termRepository.findFirstByCurrentTrue().orElseThrow(
                () -> new IllegalStateException("No current term configured"));
    }

    // ----- Set marks -----

    @Transactional
    public void setOutOf(Long subjectId, Long classId, Long streamId, Long examId, int outOf) {
        Optional<MarkSetting> existing = streamId != null
                ? markSettingRepository.findBySubjectIdAndSchoolClassIdAndStreamIdAndExamId(subjectId, classId, streamId, examId)
                : markSettingRepository.findBySubjectIdAndSchoolClassIdAndStreamIsNullAndExamId(subjectId, classId, examId);
        MarkSetting setting = existing.orElseGet(MarkSetting::new);
        setting.setSubject(subjectRepository.getReferenceById(subjectId));
        setting.setSchoolClass(schoolClassRepository.getReferenceById(classId));
        setting.setStream(streamId != null ? streamRepository.getReferenceById(streamId) : null);
        setting.setExam(examRepository.getReferenceById(examId));
        setting.setOutOf(outOf);
        markSettingRepository.save(setting);
    }

    // ----- Allocations -----

    @Transactional(readOnly = true)
    public List<Student> classRoster(Long classId) {
        return studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId);
    }

    /**
     * Students taking a subject for a class/term: the explicit allocations, or
     * the whole class when none have been made (subjects are compulsory by default).
     */
    @Transactional(readOnly = true)
    public List<Student> takers(Long subjectId, Long termId, Long classId) {
        List<SubjectAllocation> allocations = subjectAllocationRepository.findForClass(subjectId, termId, classId);
        if (allocations.isEmpty()) {
            return studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId);
        }
        return allocations.stream()
                .map(SubjectAllocation::getStudent)
                .sorted(Comparator.comparing(Student::getName))
                .toList();
    }

    @Transactional(readOnly = true)
    public Set<Long> allocatedStudentIds(Long subjectId, Long termId, Long classId) {
        return subjectAllocationRepository.findForClass(subjectId, termId, classId).stream()
                .map(a -> a.getStudent().getId())
                .collect(Collectors.toSet());
    }

    @Transactional
    public void saveAllocations(Long subjectId, Long termId, Long classId, Set<Long> studentIds) {
        Map<Long, SubjectAllocation> existing = subjectAllocationRepository
                .findForClass(subjectId, termId, classId).stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity()));
        for (Student student : studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId)) {
            boolean selected = studentIds.contains(student.getId());
            SubjectAllocation allocation = existing.get(student.getId());
            if (selected && allocation == null) {
                SubjectAllocation created = new SubjectAllocation();
                created.setStudent(student);
                created.setSubject(subjectRepository.getReferenceById(subjectId));
                created.setTerm(termRepository.getReferenceById(termId));
                subjectAllocationRepository.save(created);
            } else if (!selected && allocation != null) {
                subjectAllocationRepository.delete(allocation);
            }
        }
    }

    // ----- Marks -----

    @Transactional(readOnly = true)
    public int outOfFor(Long subjectId, Long classId, Long streamId, Exam exam) {
        Optional<MarkSetting> setting = streamId != null
                ? markSettingRepository.findBySubjectIdAndSchoolClassIdAndStreamIdAndExamId(subjectId, classId, streamId, exam.getId())
                : Optional.empty();
        if (setting.isEmpty()) {
            setting = markSettingRepository.findBySubjectIdAndSchoolClassIdAndStreamIsNullAndExamId(subjectId, classId, exam.getId());
        }
        return setting.map(MarkSetting::getOutOf).orElse(exam.getOutOf());
    }

    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> scores(Long examId, Long subjectId, Long classId) {
        return markRepository.findForClass(examId, subjectId, classId).stream()
                .collect(Collectors.toMap(m -> m.getStudent().getId(), Mark::getScore));
    }

    @Transactional
    public void saveScores(Long examId, Long subjectId, Long classId, Map<Long, BigDecimal> entries) {
        Map<Long, Mark> existing = markRepository.findForClass(examId, subjectId, classId).stream()
                .collect(Collectors.toMap(m -> m.getStudent().getId(), Function.identity()));
        for (Map.Entry<Long, BigDecimal> entry : entries.entrySet()) {
            Mark mark = existing.get(entry.getKey());
            if (mark == null) {
                mark = new Mark();
                mark.setStudent(studentRepository.getReferenceById(entry.getKey()));
                mark.setSubject(subjectRepository.getReferenceById(subjectId));
                mark.setExam(examRepository.getReferenceById(examId));
            }
            mark.setScore(entry.getValue());
            markRepository.save(mark);
        }
    }

    // ----- Status / analysis / spreadsheet -----

    @Transactional(readOnly = true)
    public List<StatusRow> marksStatus(Long examId, Long classId) {
        long classSize = studentRepository
                .findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId).size();
        Map<Long, Long> entered = markRepository.countBySubjectForExamAndClass(examId, classId).stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        return subjectRepository.findAllByOrderByName().stream()
                .map(subject -> new StatusRow(subject, entered.getOrDefault(subject.getId(), 0L), classSize))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectMean> subjectMeans(Long examId, Long classId) {
        List<Mark> marks = markRepository.findForExamAndClass(examId, classId);
        Map<Long, List<Mark>> bySubject = marks.stream()
                .collect(Collectors.groupingBy(m -> m.getSubject().getId()));
        List<SubjectMean> means = new ArrayList<>();
        for (Subject subject : subjectRepository.findAllByOrderByName()) {
            List<Mark> subjectMarks = bySubject.getOrDefault(subject.getId(), List.of());
            if (subjectMarks.isEmpty()) {
                continue;
            }
            BigDecimal sum = subjectMarks.stream().map(Mark::getScore)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            means.add(new SubjectMean(subject,
                    sum.divide(BigDecimal.valueOf(subjectMarks.size()), 1, RoundingMode.HALF_UP),
                    subjectMarks.size()));
        }
        return means;
    }

    /**
     * Full results matrix for a class in one exam, ranked by total score.
     */
    @Transactional(readOnly = true)
    public List<StudentResult> results(Long examId, Long classId) {
        List<Mark> marks = markRepository.findForExamAndClass(examId, classId);
        Map<Long, Map<Long, BigDecimal>> byStudent = new HashMap<>();
        Map<Long, Student> students = new HashMap<>();
        for (Mark mark : marks) {
            byStudent.computeIfAbsent(mark.getStudent().getId(), k -> new HashMap<>())
                    .put(mark.getSubject().getId(), mark.getScore());
            students.putIfAbsent(mark.getStudent().getId(), mark.getStudent());
        }
        record Unranked(Student student, Map<Long, BigDecimal> scores, BigDecimal total, BigDecimal average) {}
        List<Unranked> unranked = byStudent.entrySet().stream()
                .map(entry -> {
                    BigDecimal total = entry.getValue().values().stream()
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal average = entry.getValue().isEmpty() ? BigDecimal.ZERO
                            : total.divide(BigDecimal.valueOf(entry.getValue().size()), 1, RoundingMode.HALF_UP);
                    return new Unranked(students.get(entry.getKey()), entry.getValue(), total, average);
                })
                .sorted(Comparator.comparing(Unranked::total).reversed())
                .toList();
        List<StudentResult> ranked = new ArrayList<>();
        for (int i = 0; i < unranked.size(); i++) {
            Unranked u = unranked.get(i);
            ranked.add(new StudentResult(u.student(), u.scores(), u.total(), u.average(), i + 1));
        }
        return ranked;
    }

    @Transactional(readOnly = true)
    public String gradeFor(BigDecimal score) {
        if (score == null) {
            return "";
        }
        List<GradeBand> bands = gradeBandRepository.findAllByOrderByMinScoreDesc();
        return bands.stream()
                .filter(b -> score.intValue() >= b.getMinScore() && score.intValue() <= b.getMaxScore())
                .map(GradeBand::getGrade)
                .findFirst()
                .orElse("");
    }
}
