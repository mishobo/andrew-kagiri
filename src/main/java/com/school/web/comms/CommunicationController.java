package com.school.web.comms;

import com.school.domain.comms.SmsSettings;
import com.school.domain.core.SchoolClass;
import com.school.repository.comms.EmailLogRepository;
import com.school.repository.comms.SmsLogRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.security.AppUserDetails;
import com.school.service.comms.EmailService;
import com.school.service.comms.SmsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/communications")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT','TEACHER')")
public class CommunicationController {

    private final SmsService smsService;
    private final EmailService emailService;
    private final SmsLogRepository smsLogRepository;
    private final EmailLogRepository emailLogRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;

    public CommunicationController(SmsService smsService, EmailService emailService,
                                   SmsLogRepository smsLogRepository, EmailLogRepository emailLogRepository,
                                   SchoolClassRepository schoolClassRepository, StreamRepository streamRepository) {
        this.smsService = smsService;
        this.emailService = emailService;
        this.smsLogRepository = smsLogRepository;
        this.emailLogRepository = emailLogRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
    }

    @ModelAttribute("classes")
    public List<SchoolClass> classes() {
        return schoolClassRepository.findAllByOrderByLevelOrder();
    }

    // ----- SMS settings -----

    @GetMapping("/settings")
    @PreAuthorize("hasRole('SCHOOL_ADMIN')")
    public String settings(Model model) {
        model.addAttribute("settings", smsService.settings());
        return "comms/sms-settings";
    }

    @PostMapping("/settings")
    @PreAuthorize("hasRole('SCHOOL_ADMIN')")
    public String saveSettings(@RequestParam String provider, @RequestParam(required = false) String senderId,
                               @RequestParam(required = false) String apiUrl,
                               @RequestParam(required = false) String apiKey,
                               @RequestParam(required = false) String password,
                               RedirectAttributes redirect) {
        SmsSettings settings = smsService.settings();
        settings.setProvider(provider);
        settings.setSenderId(senderId);
        settings.setApiUrl(apiUrl);
        if (apiKey != null && !apiKey.isBlank()) {
            settings.setApiKey(apiKey);
        }
        if (password != null && !password.isBlank()) {
            settings.setPassword(password);
        }
        redirect.addFlashAttribute("toast", "SMS settings saved");
        return "redirect:/communications/settings";
    }

    @PostMapping("/settings/refresh-balance")
    public String refreshBalance(RedirectAttributes redirect) {
        int balance = smsService.refreshBalance();
        redirect.addFlashAttribute("toast", "SMS balance: " + balance + " credits");
        return "redirect:/communications/settings";
    }

    // ----- Send SMS -----

    @GetMapping("/sms")
    public String sendSmsPage(@RequestParam(required = false) Long classId, Model model,
                              @AuthenticationPrincipal AppUserDetails user) {
        model.addAttribute("balance", smsService.cachedBalance(user.getSchoolId()));
        model.addAttribute("streams", classId != null
                ? streamRepository.findBySchoolClassIdOrderByName(classId) : List.of());
        return "comms/send-sms";
    }

    @PostMapping("/sms")
    public String sendSms(@RequestParam String audience,
                          @RequestParam(required = false) Long classId,
                          @RequestParam(required = false) Long streamId,
                          @RequestParam(required = false) String customNumbers,
                          @RequestParam String message,
                          @AuthenticationPrincipal AppUserDetails user,
                          RedirectAttributes redirect) {
        var logEntry = smsService.send(audience, classId, streamId, customNumbers, message,
                user.getSchoolName(), user.getDisplayName());
        redirect.addFlashAttribute("toast", logEntry.getStatus().name().equals("SENT")
                ? "SMS queued to " + logEntry.getRecipientsCount() + " recipients"
                : "SMS failed: " + logEntry.getError());
        return "redirect:/communications/sms/history";
    }

    @GetMapping("/sms/history")
    public String smsHistory(Model model) {
        model.addAttribute("logs", smsLogRepository.findTop100ByOrderByCreatedAtDesc());
        return "comms/sms-history";
    }

    // ----- Email -----

    @GetMapping("/email")
    public String sendEmailPage() {
        return "comms/send-email";
    }

    @PostMapping("/email")
    public String sendEmail(@RequestParam String audience,
                            @RequestParam(required = false) String customEmails,
                            @RequestParam String subject, @RequestParam String body,
                            @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        var logEntry = emailService.send(audience, customEmails, subject, body, user.getDisplayName());
        redirect.addFlashAttribute("toast", logEntry.getStatus().name().equals("SENT")
                ? "Email sent to " + logEntry.getRecipientsCount() + " recipients"
                : "Email failed: " + logEntry.getError());
        return "redirect:/communications/email/history";
    }

    @GetMapping("/email/history")
    public String emailHistory(Model model) {
        model.addAttribute("logs", emailLogRepository.findTop100ByOrderByCreatedAtDesc());
        return "comms/email-history";
    }
}
