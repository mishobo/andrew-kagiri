package com.school.web.academics;

import com.school.domain.academic.Exam;
import com.school.domain.academic.GradeBand;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Term;
import com.school.domain.student.Student;
import com.school.repository.academic.ExamRepository;
import com.school.repository.academic.GradeBandRepository;
import com.school.repository.academic.MarkSettingRepository;
import com.school.repository.academic.SubjectRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.TermRepository;
import com.school.service.academic.AcademicService;
import com.school.util.CsvExporter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/academics")
public class AcademicsController {

    private final AcademicService academicService;
    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final GradeBandRepository gradeBandRepository;
    private final MarkSettingRepository markSettingRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final TermRepository termRepository;

    public AcademicsController(AcademicService academicService, SubjectRepository subjectRepository,
                               ExamRepository examRepository, GradeBandRepository gradeBandRepository,
                               MarkSettingRepository markSettingRepository,
                               SchoolClassRepository schoolClassRepository, StreamRepository streamRepository,
                               TermRepository termRepository) {
        this.academicService = academicService;
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.gradeBandRepository = gradeBandRepository;
        this.markSettingRepository = markSettingRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.termRepository = termRepository;
    }

    @ModelAttribute("classes")
    public List<SchoolClass> classes() {
        return schoolClassRepository.findAllByOrderByLevelOrder();
    }

    @ModelAttribute("subjects")
    public List<com.school.domain.academic.Subject> subjects() {
        return subjectRepository.findAllByOrderByName();
    }

    @ModelAttribute("exams")
    public List<Exam> exams() {
        return examRepository.findAllByOrderByCreatedAtDesc();
    }

    @ModelAttribute("terms")
    public List<Term> terms() {
        return termRepository.findAll();
    }

    // ----- Exam settings -----

    @GetMapping("/exams")
    public String examSettings(@RequestParam(defaultValue = "exams") String tab, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("gradeBands", gradeBandRepository.findAllByOrderByMinScoreDesc());
        return "academics/exam-settings";
    }

    @PostMapping("/exams")
    public String addExam(@RequestParam String name, @RequestParam Long termId,
                          @RequestParam int outOf, @RequestParam BigDecimal percentage,
                          RedirectAttributes redirect) {
        Exam exam = new Exam();
        exam.setName(name.trim());
        exam.setTerm(termRepository.findById(termId).orElseThrow());
        exam.setOutOf(outOf);
        exam.setPercentage(percentage);
        examRepository.save(exam);
        redirect.addFlashAttribute("toast", "Exam added");
        return "redirect:/academics/exams";
    }

    @PostMapping("/exams/{id}/delete")
    public String deleteExam(@PathVariable Long id, RedirectAttributes redirect) {
        examRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Exam deleted");
        return "redirect:/academics/exams";
    }

    @PostMapping("/grades")
    public String addGrade(@RequestParam String grade, @RequestParam int minScore,
                           @RequestParam int maxScore, @RequestParam(required = false) String remark,
                           RedirectAttributes redirect) {
        GradeBand band = new GradeBand();
        band.setGrade(grade.trim());
        band.setMinScore(minScore);
        band.setMaxScore(maxScore);
        band.setRemark(remark);
        gradeBandRepository.save(band);
        redirect.addFlashAttribute("toast", "Grade added");
        return "redirect:/academics/exams?tab=grades";
    }

    @PostMapping("/grades/{id}/delete")
    public String deleteGrade(@PathVariable Long id, RedirectAttributes redirect) {
        gradeBandRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Grade deleted");
        return "redirect:/academics/exams?tab=grades";
    }

    // ----- Set marks -----

    @GetMapping("/set-marks")
    public String setMarks(Model model) {
        model.addAttribute("settings", markSettingRepository.findAllByOrderByIdDesc());
        return "academics/set-marks";
    }

    @PostMapping("/set-marks")
    public String saveSetMarks(@RequestParam Long subjectId, @RequestParam Long classId,
                               @RequestParam(required = false) Long streamId,
                               @RequestParam Long examId, @RequestParam int outOf,
                               RedirectAttributes redirect) {
        academicService.setOutOf(subjectId, classId, streamId, examId, outOf);
        redirect.addFlashAttribute("toast", "Mark settings saved");
        return "redirect:/academics/set-marks";
    }

    @PostMapping("/set-marks/{id}/delete")
    public String deleteSetMarks(@PathVariable Long id, RedirectAttributes redirect) {
        markSettingRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Mark setting removed");
        return "redirect:/academics/set-marks";
    }

    // ----- Subject allocation -----

    @GetMapping("/subjects")
    public String subjectAllocation(@RequestParam(required = false) Long classId,
                                    @RequestParam(required = false) Long subjectId,
                                    @RequestParam(required = false) Long termId,
                                    Model model) {
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedTermId", termId != null ? termId : academicService.currentTerm().getId());
        if (classId != null && subjectId != null) {
            Long effectiveTerm = termId != null ? termId : academicService.currentTerm().getId();
            model.addAttribute("roster", academicService.classRoster(classId));
            model.addAttribute("allocatedIds",
                    academicService.allocatedStudentIds(subjectId, effectiveTerm, classId));
        }
        return "academics/subject-allocation";
    }

    @PostMapping("/subjects")
    public String saveAllocation(@RequestParam Long classId, @RequestParam Long subjectId,
                                 @RequestParam Long termId,
                                 @RequestParam(name = "studentIds", required = false) List<Long> studentIds,
                                 RedirectAttributes redirect) {
        academicService.saveAllocations(subjectId, termId, classId,
                studentIds != null ? new HashSet<>(studentIds) : Set.of());
        redirect.addFlashAttribute("toast", "Subject allocation saved");
        return "redirect:/academics/subjects?classId=" + classId + "&subjectId=" + subjectId + "&termId=" + termId;
    }

    // ----- Record / edit marks -----

    @GetMapping({"/record-marks", "/edit-marks"})
    public String recordMarks(@RequestParam(required = false) Long classId,
                              @RequestParam(required = false) Long subjectId,
                              @RequestParam(required = false) Long examId,
                              Model model) {
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedExamId", examId);
        if (classId != null && subjectId != null && examId != null) {
            Exam exam = examRepository.findById(examId).orElseThrow();
            model.addAttribute("outOf", academicService.outOfFor(subjectId, classId, null, exam));
            model.addAttribute("roster",
                    academicService.takers(subjectId, exam.getTerm().getId(), classId));
            model.addAttribute("scores", academicService.scores(examId, subjectId, classId));
        }
        return "academics/record-marks";
    }

    @PostMapping("/record-marks")
    public String saveMarks(@RequestParam Long classId, @RequestParam Long subjectId,
                            @RequestParam Long examId, @RequestParam Map<String, String> params,
                            RedirectAttributes redirect) {
        Map<Long, BigDecimal> entries = new HashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("score_") && !value.isBlank()) {
                entries.put(Long.valueOf(key.substring("score_".length())), new BigDecimal(value));
            }
        });
        academicService.saveScores(examId, subjectId, classId, entries);
        redirect.addFlashAttribute("toast", entries.size() + " marks saved");
        return "redirect:/academics/record-marks?classId=" + classId
                + "&subjectId=" + subjectId + "&examId=" + examId;
    }

    // ----- Marks status -----

    @GetMapping("/marks-status")
    public String marksStatus(@RequestParam(required = false) Long classId,
                              @RequestParam(required = false) Long examId,
                              Model model) {
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedExamId", examId);
        if (classId != null && examId != null) {
            model.addAttribute("rows", academicService.marksStatus(examId, classId));
        }
        return "academics/marks-status";
    }

    // ----- Exam analysis -----

    @GetMapping("/analysis")
    public String analysis(@RequestParam(required = false) Long classId,
                           @RequestParam(required = false) Long examId,
                           Model model) {
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedExamId", examId);
        if (classId != null && examId != null) {
            model.addAttribute("means", academicService.subjectMeans(examId, classId));
            model.addAttribute("results", academicService.results(examId, classId));
        }
        return "academics/analysis";
    }

    // ----- Spreadsheet -----

    @GetMapping("/spreadsheet")
    public String spreadsheet(@RequestParam(required = false) Long classId,
                              @RequestParam(required = false) Long examId,
                              Model model) {
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedExamId", examId);
        if (classId != null && examId != null) {
            model.addAttribute("results", academicService.results(examId, classId));
        }
        return "academics/spreadsheet";
    }

    @GetMapping("/spreadsheet/export")
    public void exportSpreadsheet(@RequestParam Long classId, @RequestParam Long examId,
                                  HttpServletResponse response) {
        List<com.school.domain.academic.Subject> allSubjects = subjectRepository.findAllByOrderByName();
        List<AcademicService.StudentResult> results = academicService.results(examId, classId);
        List<String> headers = new ArrayList<>(List.of("Rank", "ADM No", "Name"));
        allSubjects.forEach(s -> headers.add(s.getName()));
        headers.add("Total");
        headers.add("Average");
        CsvExporter.write(response, "marks-spreadsheet.csv", headers, results, r -> {
            List<Object> row = new ArrayList<>(List.of(r.rank(), r.student().getAdmNo(), r.student().getName()));
            for (com.school.domain.academic.Subject subject : allSubjects) {
                BigDecimal score = r.scores().get(subject.getId());
                row.add(score != null ? score : "");
            }
            row.add(r.total());
            row.add(r.average());
            return row;
        });
    }
}
