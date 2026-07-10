package com.school.web.staff;

import com.school.domain.staff.Staff;
import com.school.domain.student.StudentAttendance;
import com.school.repository.staff.StaffRepository;
import com.school.service.student.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/staff/attendance")
public class StaffAttendanceController {

    private final AttendanceService attendanceService;
    private final StaffRepository staffRepository;

    public StaffAttendanceController(AttendanceService attendanceService, StaffRepository staffRepository) {
        this.attendanceService = attendanceService;
        this.staffRepository = staffRepository;
    }

    @GetMapping
    public String sheet(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        Model model) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        model.addAttribute("date", effectiveDate);
        model.addAttribute("roster", staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE));
        model.addAttribute("marks", attendanceService.staffMarks(effectiveDate));
        return "staff/attendance-sheet";
    }

    @PostMapping
    public String save(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam Map<String, String> params, RedirectAttributes redirect) {
        Map<Long, StudentAttendance.Status> marks = new HashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("status_") && !value.isBlank()) {
                marks.put(Long.valueOf(key.substring("status_".length())),
                        StudentAttendance.Status.valueOf(value));
            }
        });
        attendanceService.saveStaffMarks(date, marks);
        redirect.addFlashAttribute("toast", "Staff attendance saved for " + date);
        return "redirect:/staff/attendance?date=" + date;
    }

    @GetMapping("/report")
    public String report(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(30);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        model.addAttribute("rows", attendanceService.staffReport(effectiveFrom, effectiveTo));
        return "staff/attendance-report";
    }
}
