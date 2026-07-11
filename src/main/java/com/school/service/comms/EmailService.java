package com.school.service.comms;

import com.school.domain.comms.EmailLog;
import com.school.domain.comms.SmsLog;
import com.school.domain.staff.Staff;
import com.school.repository.comms.EmailLogRepository;
import com.school.repository.staff.StaffRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class EmailService {

    private final EmailLogRepository logRepository;
    private final StaffRepository staffRepository;
    private final ObjectProvider<JavaMailSender> mailSender;

    public EmailService(EmailLogRepository logRepository, StaffRepository staffRepository,
                        ObjectProvider<JavaMailSender> mailSender) {
        this.logRepository = logRepository;
        this.staffRepository = staffRepository;
        this.mailSender = mailSender;
    }

    @Transactional(readOnly = true)
    public Set<String> resolveRecipients(String audience, String customEmails) {
        Set<String> emails = new LinkedHashSet<>();
        switch (audience) {
            case "TEACHERS" -> staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).stream()
                    .filter(s -> s.getEmploymentType() == Staff.EmploymentType.TEACHING)
                    .forEach(s -> addIfPresent(emails, s.getEmail()));
            case "ALL_STAFF" -> staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE)
                    .forEach(s -> addIfPresent(emails, s.getEmail()));
            case "CUSTOM" -> {
                if (customEmails != null) {
                    Arrays.stream(customEmails.split("[,;\\s]+"))
                            .filter(e -> e.contains("@"))
                            .forEach(emails::add);
                }
            }
            default -> { }
        }
        return emails;
    }

    private void addIfPresent(Set<String> emails, String email) {
        if (email != null && email.contains("@")) {
            emails.add(email.trim());
        }
    }

    @Transactional
    public EmailLog send(String audience, String customEmails, String subject, String body, String sentBy) {
        Set<String> recipients = resolveRecipients(audience, customEmails);
        EmailLog logEntry = new EmailLog();
        logEntry.setAudience(audience.equals("CUSTOM") ? "Custom Emails"
                : audience.equals("TEACHERS") ? "Teachers" : "All Staff");
        logEntry.setRecipientsCount(recipients.size());
        logEntry.setSubject(subject);
        logEntry.setBody(body);
        logEntry.setSentBy(sentBy);

        JavaMailSender sender = mailSender.getIfAvailable();
        if (recipients.isEmpty()) {
            logEntry.setStatus(SmsLog.Status.FAILED);
            logEntry.setError("No recipients with email addresses matched the selection");
        } else if (sender == null) {
            logEntry.setStatus(SmsLog.Status.FAILED);
            logEntry.setError("Email (SMTP) is not configured — set spring.mail.* properties");
        } else {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setBcc(recipients.toArray(String[]::new));
                message.setSubject(subject);
                message.setText(body);
                sender.send(message);
            } catch (Exception e) {
                logEntry.setStatus(SmsLog.Status.FAILED);
                logEntry.setError(e.getMessage() != null && e.getMessage().length() > 250
                        ? e.getMessage().substring(0, 250) : e.getMessage());
            }
        }
        return logRepository.save(logEntry);
    }
}
