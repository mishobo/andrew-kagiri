package com.school.service.comms;

import com.school.domain.comms.SmsLog;
import com.school.domain.comms.SmsSettings;
import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import com.school.repository.comms.SmsLogRepository;
import com.school.repository.comms.SmsSettingsRepository;
import com.school.repository.staff.StaffRepository;
import com.school.repository.student.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Airtouch/LEMBUR-style HTTP SMS client. Each school stores its own provider
 * credentials in sms_settings. The provider expects a GET/POST with api key,
 * sender id, destination and message; the exact URL comes from settings so
 * different LEMBUR deployments work without code changes.
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final SmsSettingsRepository settingsRepository;
    private final SmsLogRepository logRepository;
    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final RestClient restClient = RestClient.create();

    public SmsService(SmsSettingsRepository settingsRepository, SmsLogRepository logRepository,
                      StudentRepository studentRepository, StaffRepository staffRepository) {
        this.settingsRepository = settingsRepository;
        this.logRepository = logRepository;
        this.studentRepository = studentRepository;
        this.staffRepository = staffRepository;
    }

    @Transactional
    public SmsSettings settings() {
        return settingsRepository.findFirstByOrderById()
                .orElseGet(() -> settingsRepository.save(new SmsSettings()));
    }

    /** Cached balance for the header badge; never hits the network. */
    @Transactional(readOnly = true)
    public int cachedBalance(Long schoolId) {
        return settingsRepository.findBySchoolId(schoolId)
                .map(SmsSettings::getBalanceCache)
                .orElse(0);
    }

    /** Queries the provider for the live credit balance and caches it. */
    @Transactional
    public int refreshBalance() {
        SmsSettings settings = settings();
        if (!settings.isConfigured()) {
            return settings.getBalanceCache();
        }
        try {
            String body = restClient.get()
                    .uri(settings.getApiUrl() + "balance&api_key={key}", settings.getApiKey())
                    .retrieve()
                    .body(String.class);
            // providers respond with a bare number or {"balance": N}
            String digits = body != null ? body.replaceAll("[^0-9]", "") : "";
            if (!digits.isEmpty()) {
                settings.setBalanceCache(Integer.parseInt(digits));
            }
        } catch (Exception e) {
            log.warn("SMS balance check failed: {}", e.getMessage());
        }
        settings.setBalanceCheckedAt(LocalDateTime.now());
        return settings.getBalanceCache();
    }

    public record Recipients(String label, Set<String> phones) {}

    @Transactional(readOnly = true)
    public Recipients resolveRecipients(String audience, Long classId, Long streamId, String customNumbers) {
        Set<String> phones = new LinkedHashSet<>();
        String label = audience;
        switch (audience) {
            case "PARENTS" -> {
                List<Student> students = studentRepository.findAll().stream()
                        .filter(s -> s.getStatus() == Student.Status.ACTIVE)
                        .filter(s -> classId == null || s.getSchoolClass().getId().equals(classId))
                        .filter(s -> streamId == null || (s.getStream() != null && s.getStream().getId().equals(streamId)))
                        .toList();
                students.forEach(s -> {
                    if (s.getGuardianPhone() != null && !s.getGuardianPhone().isBlank()) {
                        phones.add(s.getGuardianPhone().trim());
                    }
                });
                label = "Parents" + (classId != null ? " (filtered by class)" : " (all classes)");
            }
            case "TEACHERS" -> {
                staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).stream()
                        .filter(s -> s.getEmploymentType() == Staff.EmploymentType.TEACHING)
                        .forEach(s -> {
                            if (s.getPhone() != null && !s.getPhone().isBlank()) {
                                phones.add(s.getPhone().trim());
                            }
                        });
                label = "Teachers";
            }
            case "ALL_STAFF" -> {
                staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).forEach(s -> {
                    if (s.getPhone() != null && !s.getPhone().isBlank()) {
                        phones.add(s.getPhone().trim());
                    }
                });
                label = "All Staff";
            }
            case "CUSTOM" -> {
                if (customNumbers != null) {
                    Arrays.stream(customNumbers.split("[,;\\s]+"))
                            .filter(n -> !n.isBlank())
                            .forEach(phones::add);
                }
                label = "Custom Numbers";
            }
            default -> { }
        }
        return new Recipients(label, phones);
    }

    /**
     * Sends the message to every recipient through the configured provider and
     * logs the outcome. The school name is appended to every message.
     */
    @Transactional
    public SmsLog send(String audience, Long classId, Long streamId, String customNumbers,
                       String message, String schoolName, String sentBy) {
        Recipients recipients = resolveRecipients(audience, classId, streamId, customNumbers);
        SmsSettings settings = settings();
        String fullMessage = message.trim() + "\n- " + schoolName;

        SmsLog logEntry = new SmsLog();
        logEntry.setAudience(recipients.label());
        logEntry.setRecipientsCount(recipients.phones().size());
        logEntry.setMessage(fullMessage);
        logEntry.setSentBy(sentBy);

        if (recipients.phones().isEmpty()) {
            logEntry.setStatus(SmsLog.Status.FAILED);
            logEntry.setError("No recipients with phone numbers matched the selection");
        } else if (!settings.isConfigured()) {
            logEntry.setStatus(SmsLog.Status.FAILED);
            logEntry.setError("SMS provider is not configured — set the API URL and key in SMS Settings");
        } else {
            int failed = 0;
            for (String phone : recipients.phones()) {
                try {
                    restClient.post()
                            .uri(settings.getApiUrl())
                            .body(java.util.Map.of(
                                    "api_key", settings.getApiKey(),
                                    "sender_id", settings.getSenderId() != null ? settings.getSenderId() : "",
                                    "phone", phone,
                                    "message", fullMessage))
                            .retrieve()
                            .toBodilessEntity();
                } catch (Exception e) {
                    failed++;
                }
            }
            if (failed == recipients.phones().size()) {
                logEntry.setStatus(SmsLog.Status.FAILED);
                logEntry.setError("Provider rejected all messages — check credentials and balance");
            } else {
                settings.setBalanceCache(Math.max(0,
                        settings.getBalanceCache() - (recipients.phones().size() - failed)));
            }
        }
        return logRepository.save(logEntry);
    }
}
