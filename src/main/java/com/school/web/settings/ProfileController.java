package com.school.web.settings;

import com.school.domain.core.ActivityLog;
import com.school.domain.core.User;
import com.school.repository.core.ActivityLogRepository;
import com.school.repository.core.UserRepository;
import com.school.security.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepository, ActivityLogRepository activityLogRepository,
                             PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String profile(@RequestParam(defaultValue = "personal") String tab,
                          @AuthenticationPrincipal AppUserDetails current, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("user", userRepository.findById(current.getUserId()).orElseThrow());
        model.addAttribute("activity",
                activityLogRepository.findTop50ByUserIdOrderByCreatedAtDesc(current.getUserId()));
        return "profile/index";
    }

    @PostMapping("/personal")
    public String savePersonal(@RequestParam String name, @RequestParam String email,
                               @RequestParam(required = false) String phone,
                               @AuthenticationPrincipal AppUserDetails current, RedirectAttributes redirect) {
        User user = userRepository.findById(current.getUserId()).orElseThrow();
        if (!user.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmailIgnoreCase(email)) {
            redirect.addFlashAttribute("toast", "That email is already in use");
            return "redirect:/profile";
        }
        user.setName(name.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPhone(phone);
        userRepository.save(user);
        log(current, "PROFILE_UPDATE", "Updated personal information");
        redirect.addFlashAttribute("toast", "Profile saved — changes to your name show after next sign-in");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 @AuthenticationPrincipal AppUserDetails current, RedirectAttributes redirect) {
        User user = userRepository.findById(current.getUserId()).orElseThrow();
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            redirect.addFlashAttribute("toast", "Current password is incorrect");
        } else if (!newPassword.equals(confirmPassword)) {
            redirect.addFlashAttribute("toast", "New passwords do not match");
        } else if (newPassword.length() < 8) {
            redirect.addFlashAttribute("toast", "Password must be at least 8 characters");
        } else {
            user.setPasswordHash(passwordEncoder.encode(newPassword));
            userRepository.save(user);
            log(current, "PASSWORD_CHANGE", "Changed account password");
            redirect.addFlashAttribute("toast", "Password changed");
        }
        return "redirect:/profile?tab=security";
    }

    private void log(AppUserDetails current, String action, String detail) {
        ActivityLog entry = new ActivityLog();
        entry.setSchoolId(current.getSchoolId());
        entry.setUserId(current.getUserId());
        entry.setAction(action);
        entry.setDetail(detail);
        activityLogRepository.save(entry);
    }
}
