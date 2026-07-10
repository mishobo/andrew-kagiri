package com.school.web.students;

import com.school.domain.core.SchoolClass;
import com.school.domain.student.StudentAttendance;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.service.student.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/students/attendance")
public class StudentAttendanceController {

    private final AttendanceService attendanceService;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;

    public StudentAttendanceController(AttendanceService attendanceService,
                                       SchoolClassRepository schoolClassRepository,
                                       StreamRepository streamRepository) {
        this.attendanceService = attendanceService;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
    }

    @ModelAttribute("classes")
    public List<SchoolClass> classes() {
        return schoolClassRepository.findAllByOrderByLevelOrder();
    }

    @GetMapping
    public String sheet(@RequestParam(required = false) Long classId,
                        @RequestParam(required = false) Long streamId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        Model model) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        model.addAttribute("date", effectiveDate);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedStreamId", streamId);
        if (classId != null) {
            model.addAttribute("streams", streamRepository.findBySchoolClassIdOrderByName(classId));
            var roster = attendanceService.classRoster(classId, streamId);
            model.addAttribute("roster", roster);
            model.addAttribute("marks", attendanceService.studentMarks(roster, effectiveDate));
        }
        return "students/attendance-sheet";
    }

    @PostMapping
    public String save(@RequestParam Long classId,
                       @RequestParam(required = false) Long streamId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam Map<String, String> params,
                       RedirectAttributes redirect) {
        Map<Long, StudentAttendance.Status> marks = new HashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("status_") && !value.isBlank()) {
                marks.put(Long.valueOf(key.substring("status_".length())),
                        StudentAttendance.Status.valueOf(value));
            }
        });
        attendanceService.saveStudentMarks(classId, streamId, date, marks);
        redirect.addFlashAttribute("toast", "Attendance saved for " + date);
        return "redirect:/students/attendance?classId=" + classId + "&date=" + date
                + (streamId != null ? "&streamId=" + streamId : "");
    }

    @GetMapping("/report")
    public String report(@RequestParam(required = false) Long classId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(30);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        model.addAttribute("selectedClassId", classId);
        if (classId != null) {
            model.addAttribute("rows", attendanceService.studentReport(classId, effectiveFrom, effectiveTo));
            model.addAttribute("selectedClass", schoolClassRepository.findById(classId).orElse(null));
        }
        return "students/attendance-report";
    }
}
