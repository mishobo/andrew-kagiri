package com.school.web.students;

import com.school.domain.core.SchoolClass;
import com.school.domain.student.Student;
import com.school.dto.student.StudentForm;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.student.StudentRepository;
import com.school.security.AppUserDetails;
import com.school.service.student.StudentService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final com.school.util.ListExporter listExporter;

    public StudentController(StudentService studentService, StudentRepository studentRepository,
                             SchoolClassRepository schoolClassRepository, StreamRepository streamRepository,
                             com.school.util.ListExporter listExporter) {
        this.studentService = studentService;
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.listExporter = listExporter;
    }

    @ModelAttribute("classes")
    public List<SchoolClass> classes() {
        return schoolClassRepository.findAllByOrderByLevelOrder();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Student.Gender gender,
                       @RequestParam(required = false) Student.Category category,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       Model model) {
        Page<Student> students = studentService.page(Student.Status.ACTIVE, q, classId, gender, category, page, size);
        model.addAttribute("students", students);
        model.addAttribute("stats", studentService.stats(Student.Status.ACTIVE));
        return "students/list";
    }

    @GetMapping("/transferred")
    public String transferred(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("students", studentService.page(Student.Status.TRANSFERRED, null, null, null, null, page, 20));
        model.addAttribute("title", "Transferred Students");
        model.addAttribute("status", "TRANSFERRED");
        return "students/exited";
    }

    @GetMapping("/alumni")
    public String alumni(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("students", studentService.page(Student.Status.ALUMNI, null, null, null, null, page, 20));
        model.addAttribute("title", "Alumni");
        model.addAttribute("status", "ALUMNI");
        return "students/exited";
    }

    @GetMapping("/class-list")
    public String classList(@RequestParam(required = false) Long classId, Model model) {
        model.addAttribute("byClass", studentService.stats(Student.Status.ACTIVE).byClass());
        if (classId != null) {
            model.addAttribute("selectedClass", schoolClassRepository.findById(classId).orElse(null));
            model.addAttribute("roster", studentRepository
                    .findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId));
        }
        return "students/class-list";
    }

    @GetMapping("/id-cards")
    public String idCards(@RequestParam(required = false) Long classId, Model model) {
        List<Student> students = classId != null
                ? studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId)
                : List.of();
        model.addAttribute("cardStudents", students);
        model.addAttribute("selectedClassId", classId);
        return "students/id-cards";
    }

    @GetMapping("/new")
    public String admitForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new StudentForm());
        }
        model.addAttribute("streams", allStreams());
        return "students/form";
    }

    @PostMapping
    public String admit(@Valid @ModelAttribute("form") StudentForm form, BindingResult binding,
                        @AuthenticationPrincipal AppUserDetails user, Model model,
                        RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("streams", allStreams());
            return "students/form";
        }
        Student student = studentService.admit(form, user.getSchoolId());
        redirect.addFlashAttribute("toast", "Pupil admitted with ADM No. " + student.getAdmNo());
        return "redirect:/students";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("student", studentRepository.findById(id).orElseThrow());
        return "students/view";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Student student = studentRepository.findById(id).orElseThrow();
        if (!model.containsAttribute("form")) {
            StudentForm form = new StudentForm();
            form.setName(student.getName());
            form.setGender(student.getGender());
            form.setDateOfBirth(student.getDateOfBirth());
            form.setClassId(student.getSchoolClass().getId());
            form.setStreamId(student.getStream() != null ? student.getStream().getId() : null);
            form.setCategory(student.getCategory());
            form.setGuardianName(student.getGuardianName());
            form.setGuardianPhone(student.getGuardianPhone());
            form.setUpiNo(student.getUpiNo());
            form.setAdmissionDate(student.getAdmissionDate());
            model.addAttribute("form", form);
        }
        model.addAttribute("student", student);
        model.addAttribute("streams", allStreams());
        return "students/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") StudentForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("student", studentRepository.findById(id).orElseThrow());
            model.addAttribute("streams", allStreams());
            return "students/form";
        }
        studentService.update(id, form);
        redirect.addFlashAttribute("toast", "Student updated");
        return "redirect:/students/" + id;
    }

    @PostMapping("/{id}/transfer")
    public String transfer(@PathVariable Long id,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        studentService.transfer(id, date, remarks);
        redirect.addFlashAttribute("toast", "Student marked as transferred");
        return "redirect:/students";
    }

    @PostMapping("/{id}/alumni")
    public String toAlumni(@PathVariable Long id,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        studentService.toAlumni(id, date, remarks);
        redirect.addFlashAttribute("toast", "Student moved to alumni");
        return "redirect:/students";
    }

    @PostMapping("/{id}/reinstate")
    public String reinstate(@PathVariable Long id, RedirectAttributes redirect) {
        studentService.reinstate(id);
        redirect.addFlashAttribute("toast", "Student reinstated");
        return "redirect:/students";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        studentService.delete(id);
        redirect.addFlashAttribute("toast", "Student deleted");
        return "redirect:/students";
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Student.Gender gender,
                       @RequestParam(required = false) Student.Category category,
                       @RequestParam(defaultValue = "csv") String format,
                       @org.springframework.security.core.annotation.AuthenticationPrincipal AppUserDetails user,
                       HttpServletResponse response) {
        List<Student> students = studentService.list(Student.Status.ACTIVE, q, classId, gender, category);
        listExporter.write(response, format, "students", "Students List", user.getSchoolName(),
                List.of("ADM No", "Name", "Gender", "Class", "Stream", "Category", "Guardian", "Phone", "Admitted"),
                students,
                s -> List.of(s.getAdmNo(), s.getName(), s.getGender(),
                        s.getSchoolClass().getName(),
                        s.getStream() != null ? s.getStream().getName() : "",
                        s.getCategory(),
                        s.getGuardianName() != null ? s.getGuardianName() : "",
                        s.getGuardianPhone() != null ? s.getGuardianPhone() : "",
                        s.getAdmissionDate()));
    }

    private Map<Long, List<com.school.domain.core.Stream>> allStreams() {
        return schoolClassRepository.findAllByOrderByLevelOrder().stream()
                .collect(Collectors.toMap(SchoolClass::getId,
                        c -> streamRepository.findBySchoolClassIdOrderByName(c.getId())));
    }
}
