package com.school.web.staff;

import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import com.school.dto.staff.StaffForm;
import com.school.repository.staff.StaffRepository;
import com.school.service.staff.StaffService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final StaffService staffService;
    private final StaffRepository staffRepository;
    private final com.school.util.ListExporter listExporter;

    public StaffController(StaffService staffService, StaffRepository staffRepository,
                           com.school.util.ListExporter listExporter) {
        this.staffService = staffService;
        this.staffRepository = staffRepository;
        this.listExporter = listExporter;
    }

    @ModelAttribute("staffRoles")
    public List<String> staffRoles() {
        return Staff.ROLES;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       @RequestParam(required = false) Student.Gender gender,
                       @RequestParam(required = false) Staff.EmploymentType employmentType,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       Model model) {
        model.addAttribute("staffPage", staffService.page(Staff.Status.ACTIVE, q, role, gender, employmentType, page, size));
        model.addAttribute("stats", staffService.stats(Staff.Status.ACTIVE));
        return "staff/list";
    }

    @GetMapping("/former")
    public String former(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("staffPage", staffService.page(Staff.Status.FORMER, null, null, null, null, page, 20));
        return "staff/former";
    }

    @GetMapping("/new")
    public String addForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new StaffForm());
        }
        return "staff/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") StaffForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "staff/form";
        }
        staffService.create(form);
        redirect.addFlashAttribute("toast", "Staff member added");
        return "redirect:/staff";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("staff", staffRepository.findById(id).orElseThrow());
        return "staff/view";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Staff staff = staffRepository.findById(id).orElseThrow();
        if (!model.containsAttribute("form")) {
            StaffForm form = new StaffForm();
            form.setIdPassport(staff.getIdPassport());
            form.setName(staff.getName());
            form.setGender(staff.getGender());
            form.setStaffRole(staff.getStaffRole());
            form.setEmploymentType(staff.getEmploymentType());
            form.setPhone(staff.getPhone());
            form.setEmail(staff.getEmail());
            form.setTscNo(staff.getTscNo());
            form.setHireDate(staff.getHireDate());
            model.addAttribute("form", form);
        }
        model.addAttribute("staff", staff);
        return "staff/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") StaffForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("staff", staffRepository.findById(id).orElseThrow());
            return "staff/form";
        }
        staffService.update(id, form);
        redirect.addFlashAttribute("toast", "Staff member updated");
        return "redirect:/staff/" + id;
    }

    @PostMapping("/{id}/former")
    public String markFormer(@PathVariable Long id,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        staffService.markFormer(id, date, remarks);
        redirect.addFlashAttribute("toast", "Staff member marked as former");
        return "redirect:/staff";
    }

    @PostMapping("/{id}/reinstate")
    public String reinstate(@PathVariable Long id, RedirectAttributes redirect) {
        staffService.reinstate(id);
        redirect.addFlashAttribute("toast", "Staff member reinstated");
        return "redirect:/staff";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        staffService.delete(id);
        redirect.addFlashAttribute("toast", "Staff member deleted");
        return "redirect:/staff";
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       @RequestParam(required = false) Student.Gender gender,
                       @RequestParam(required = false) Staff.EmploymentType employmentType,
                       @RequestParam(defaultValue = "csv") String format,
                       @org.springframework.security.core.annotation.AuthenticationPrincipal com.school.security.AppUserDetails user,
                       HttpServletResponse response) {
        List<Staff> staff = staffService.list(Staff.Status.ACTIVE, q, role, gender, employmentType);
        listExporter.write(response, format, "staff", "Staff List", user.getSchoolName(),
                List.of("ID/Passport", "Name", "Gender", "Role", "Employment", "Phone", "Email", "TSC No"),
                staff,
                s -> List.of(s.getIdPassport(), s.getName(), s.getGender(), s.getStaffRole(),
                        s.getEmploymentType(),
                        s.getPhone() != null ? s.getPhone() : "",
                        s.getEmail() != null ? s.getEmail() : "",
                        s.getTscNo() != null ? s.getTscNo() : ""));
    }
}
