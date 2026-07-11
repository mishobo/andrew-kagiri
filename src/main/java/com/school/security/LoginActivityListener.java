package com.school.security;

import com.school.domain.core.ActivityLog;
import com.school.repository.core.ActivityLogRepository;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class LoginActivityListener {

    private final ActivityLogRepository activityLogRepository;

    public LoginActivityListener(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @EventListener
    public void onLogin(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof AppUserDetails user) {
            ActivityLog log = new ActivityLog();
            log.setSchoolId(user.getSchoolId());
            log.setUserId(user.getUserId());
            log.setAction("LOGIN");
            log.setDetail("Signed in");
            activityLogRepository.save(log);
        }
    }
}
