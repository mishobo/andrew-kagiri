package com.school.web.settings;

import com.school.domain.core.AcademicYear;
import com.school.domain.core.School;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Stream;
import com.school.domain.core.Term;
import com.school.domain.core.User;
import com.school.repository.core.AcademicYearRepository;
import com.school.repository.core.RoleRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.core.UserRepository;
import com.school.security.AppUserDetails;
import com.school.service.core.OnboardingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/settings")
@PreAuthorize("hasRole('SCHOOL_ADMIN')")
public class SystemSettingsController {

    private final SchoolRepository schoolRepository;
    private final AcademicYearRepository academicYearRepository;
    private final TermRepository termRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OnboardingService onboardingService;

    public SystemSettingsController(SchoolRepository schoolRepository,
                                    AcademicYearRepository academicYearRepository, TermRepository termRepository,
                                    SchoolClassRepository schoolClassRepository, StreamRepository streamRepository,
                                    UserRepository userRepository, RoleRepository roleRepository,
                                    PasswordEncoder passwordEncoder, OnboardingService onboardingService) {
        this.schoolRepository = schoolRepository;
        this.academicYearRepository = academicYearRepository;
        this.termRepository = termRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.onboardingService = onboardingService;
    }

    @GetMapping
    public String settings(@RequestParam(defaultValue = "school") String tab,
                           @AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("school", schoolRepository.findById(user.getSchoolId()).orElseThrow());
        List<AcademicYear> years = academicYearRepository.findAllByOrderByYearDesc();
        model.addAttribute("years", years);
        model.addAttribute("termsByYear", years.stream().collect(Collectors.toMap(
                AcademicYear::getId,
                y -> termRepository.findByAcademicYearIdOrderByTermNumber(y.getId()))));
        List<SchoolClass> classes = schoolClassRepository.findAllByOrderByLevelOrder();
        model.addAttribute("classes", classes);
        model.addAttribute("streamsByClass", classes.stream().collect(Collectors.toMap(
                SchoolClass::getId,
                c -> streamRepository.findBySchoolClassIdOrderByName(c.getId()))));
        model.addAttribute("users", userRepository.findBySchoolIdOrderByName(user.getSchoolId()));
        model.addAttribute("roles", roleRepository.findAll());
        return "settings/index";
    }

    // ----- school profile -----

    @PostMapping("/school")
    public String saveSchool(@RequestParam String name, @RequestParam(required = false) String motto,
                             @RequestParam(required = false) String address,
                             @RequestParam(required = false) String county,
                             @RequestParam(required = false) String phone,
                             @RequestParam(required = false) String email,
                             @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        School school = schoolRepository.findById(user.getSchoolId()).orElseThrow();
        school.setName(name.trim());
        school.setMotto(motto);
        school.setAddress(address);
        school.setCounty(county);
        school.setPhone(phone);
        school.setEmail(email);
        schoolRepository.save(school);
        redirect.addFlashAttribute("toast", "School profile saved — sign in again to refresh the header");
        return "redirect:/settings";
    }

    // ----- academic calendar -----

    @PostMapping("/years")
    public String addYear(@RequestParam int year, RedirectAttributes redirect) {
        onboardingService.createAcademicCalendarIfAbsent(year);
        redirect.addFlashAttribute("toast", "Academic year " + year + " created with 3 terms");
        return "redirect:/settings?tab=academic";
    }

    @PostMapping("/terms/{id}/current")
    public String setCurrentTerm(@PathVariable Long id, RedirectAttributes redirect) {
        termRepository.findAll().forEach(t -> t.setCurrent(false));
        Term term = termRepository.findById(id).orElseThrow();
        term.setCurrent(true);
        term.getAcademicYear().setCurrent(true);
        academicYearRepository.findAllByOrderByYearDesc().forEach(y ->
                y.setCurrent(y.getId().equals(term.getAcademicYear().getId())));
        redirect.addFlashAttribute("toast", term.getName() + " " + term.getAcademicYear().getYear()
                + " is now the current term");
        return "redirect:/settings?tab=academic";
    }

    @PostMapping("/terms/{id}/dates")
    public String setTermDates(@PathVariable Long id,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                               RedirectAttributes redirect) {
        Term term = termRepository.findById(id).orElseThrow();
        term.setStartDate(startDate);
        term.setEndDate(endDate);
        redirect.addFlashAttribute("toast", "Term dates updated");
        return "redirect:/settings?tab=academic";
    }

    // ----- classes & streams -----

    @PostMapping("/classes")
    public String addClass(@RequestParam String name, RedirectAttributes redirect) {
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setName(name.trim().toUpperCase());
        schoolClass.setLevelOrder((int) schoolClassRepository.count());
        schoolClassRepository.save(schoolClass);
        redirect.addFlashAttribute("toast", "Class added");
        return "redirect:/settings?tab=classes";
    }

    @PostMapping("/streams")
    public String addStream(@RequestParam Long classId, @RequestParam String name, RedirectAttributes redirect) {
        Stream stream = new Stream();
        stream.setSchoolClass(schoolClassRepository.getReferenceById(classId));
        stream.setName(name.trim().toUpperCase());
        streamRepository.save(stream);
        redirect.addFlashAttribute("toast", "Stream added");
        return "redirect:/settings?tab=classes";
    }

    // ----- users -----

    @PostMapping("/users")
    public String addUser(@RequestParam String name, @RequestParam String email,
                          @RequestParam(required = false) String phone, @RequestParam Long roleId,
                          @RequestParam String password,
                          @AuthenticationPrincipal AppUserDetails current, RedirectAttributes redirect) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            redirect.addFlashAttribute("toast", "A user with this email already exists");
            return "redirect:/settings?tab=users";
        }
        User user = new User();
        user.setSchool(schoolRepository.getReferenceById(current.getSchoolId()));
        user.setRole(roleRepository.getReferenceById(roleId));
        user.setName(name.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(user);
        redirect.addFlashAttribute("toast", "User created");
        return "redirect:/settings?tab=users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails current,
                             RedirectAttributes redirect) {
        User user = userRepository.findById(id)
                .filter(u -> u.getSchool().getId().equals(current.getSchoolId()))
                .orElseThrow();
        if (user.getId().equals(current.getUserId())) {
            redirect.addFlashAttribute("toast", "You cannot deactivate your own account");
        } else {
            user.setActive(!user.isActive());
            userRepository.save(user);
            redirect.addFlashAttribute("toast", user.isActive() ? "User activated" : "User deactivated");
        }
        return "redirect:/settings?tab=users";
    }

    @PostMapping("/users/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, @RequestParam String password,
                                @AuthenticationPrincipal AppUserDetails current, RedirectAttributes redirect) {
        User user = userRepository.findById(id)
                .filter(u -> u.getSchool().getId().equals(current.getSchoolId()))
                .orElseThrow();
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(user);
        redirect.addFlashAttribute("toast", "Password reset for " + user.getName());
        return "redirect:/settings?tab=users";
    }
}
