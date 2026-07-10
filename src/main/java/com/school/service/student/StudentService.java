package com.school.service.student;

import com.school.domain.core.School;
import com.school.domain.student.Student;
import com.school.dto.student.StudentForm;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.student.StudentRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class StudentService {

    public record ClassCount(String className, long count) {}

    public record Stats(long total, long male, long female, long boarding, long day,
                        List<ClassCount> byClass) {}

    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final SchoolRepository schoolRepository;

    public StudentService(StudentRepository studentRepository, SchoolClassRepository schoolClassRepository,
                          StreamRepository streamRepository, SchoolRepository schoolRepository) {
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.schoolRepository = schoolRepository;
    }

    @Transactional(readOnly = true)
    public Stats stats(Student.Status status) {
        List<ClassCount> byClass = studentRepository.countByClass(status).stream()
                .map(row -> new ClassCount((String) row[0], (Long) row[1]))
                .toList();
        return new Stats(
                studentRepository.countByStatus(status),
                studentRepository.countByStatusAndGender(status, Student.Gender.MALE),
                studentRepository.countByStatusAndGender(status, Student.Gender.FEMALE),
                studentRepository.countByStatusAndCategory(status, Student.Category.BOARDING),
                studentRepository.countByStatusAndCategory(status, Student.Category.DAY),
                byClass);
    }

    @Transactional(readOnly = true)
    public Page<Student> page(Student.Status status, String q, Long classId, Student.Gender gender,
                              Student.Category category, int page, int size) {
        Specification<Student> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("admNo")), like)));
            }
            if (classId != null) {
                predicates.add(cb.equal(root.get("schoolClass").get("id"), classId));
            }
            if (gender != null) {
                predicates.add(cb.equal(root.get("gender"), gender));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return studentRepository.findAll(spec, PageRequest.of(page, size, Sort.by("admNo")));
    }

    @Transactional(readOnly = true)
    public List<Student> list(Student.Status status, String q, Long classId, Student.Gender gender,
                              Student.Category category) {
        return page(status, q, classId, gender, category, 0, Integer.MAX_VALUE).getContent();
    }

    @Transactional
    public Student admit(StudentForm form, Long schoolId) {
        Student student = new Student();
        student.setAdmNo(nextAdmNo(schoolId));
        apply(form, student);
        return studentRepository.save(student);
    }

    @Transactional
    public Student update(Long id, StudentForm form) {
        Student student = studentRepository.findById(id).orElseThrow();
        apply(form, student);
        return student;
    }

    @Transactional
    public void transfer(Long id, LocalDate date, String remarks) {
        exit(id, Student.Status.TRANSFERRED, date, remarks);
    }

    @Transactional
    public void toAlumni(Long id, LocalDate date, String remarks) {
        exit(id, Student.Status.ALUMNI, date, remarks);
    }

    @Transactional
    public void reinstate(Long id) {
        Student student = studentRepository.findById(id).orElseThrow();
        student.setStatus(Student.Status.ACTIVE);
        student.setExitDate(null);
        student.setExitRemarks(null);
    }

    @Transactional
    public void delete(Long id) {
        studentRepository.deleteById(id);
    }

    private void exit(Long id, Student.Status status, LocalDate date, String remarks) {
        Student student = studentRepository.findById(id).orElseThrow();
        student.setStatus(status);
        student.setExitDate(date != null ? date : LocalDate.now());
        student.setExitRemarks(remarks);
    }

    private void apply(StudentForm form, Student student) {
        student.setName(form.getName().trim().toUpperCase());
        student.setGender(form.getGender());
        student.setDateOfBirth(form.getDateOfBirth());
        student.setSchoolClass(schoolClassRepository.findById(form.getClassId()).orElseThrow());
        student.setStream(form.getStreamId() != null
                ? streamRepository.findById(form.getStreamId()).orElse(null) : null);
        student.setCategory(form.getCategory());
        student.setGuardianName(form.getGuardianName());
        student.setGuardianPhone(form.getGuardianPhone());
        student.setUpiNo(form.getUpiNo());
        if (form.getAdmissionDate() != null) {
            student.setAdmissionDate(form.getAdmissionDate());
        }
    }

    /**
     * ADM numbers look like FLC-000101: a prefix from the school name's
     * initials plus a zero-padded sequence starting at 101.
     */
    public String nextAdmNo(Long schoolId) {
        String prefix = admPrefix(schoolId);
        int next = studentRepository.maxAdmNo()
                .map(max -> {
                    int dash = max.lastIndexOf('-');
                    try {
                        return Integer.parseInt(max.substring(dash + 1)) + 1;
                    } catch (NumberFormatException e) {
                        return 101;
                    }
                })
                .orElse(101);
        return "%s-%06d".formatted(prefix, next);
    }

    public String admPrefix(Long schoolId) {
        School school = schoolRepository.findById(schoolId).orElseThrow();
        StringBuilder prefix = new StringBuilder();
        for (String word : school.getName().split("\\s+")) {
            if (Character.isLetter(word.charAt(0))) {
                prefix.append(Character.toUpperCase(word.charAt(0)));
            }
            if (prefix.length() == 3) {
                break;
            }
        }
        return prefix.isEmpty() ? "STU" : prefix.toString();
    }
}
