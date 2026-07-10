package com.school.web;

import com.school.dto.core.OnboardingForm;
import com.school.service.core.OnboardingService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/onboarding")
public class OnboardingController {

    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @GetMapping
    public String form(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new OnboardingForm());
        }
        return "auth/onboarding";
    }

    @PostMapping
    public String onboard(@Valid @ModelAttribute("form") OnboardingForm form, BindingResult binding,
                          RedirectAttributes redirect) {
        if (!binding.hasFieldErrors("schoolCode") && onboardingService.codeTaken(form.getSchoolCode())) {
            binding.rejectValue("schoolCode", "taken", "This school code is already in use");
        }
        if (!binding.hasFieldErrors("adminEmail") && onboardingService.emailTaken(form.getAdminEmail())) {
            binding.rejectValue("adminEmail", "taken", "An account with this email already exists");
        }
        if (binding.hasErrors()) {
            return "auth/onboarding";
        }
        onboardingService.onboard(form);
        redirect.addFlashAttribute("onboarded", true);
        return "redirect:/login";
    }
}
