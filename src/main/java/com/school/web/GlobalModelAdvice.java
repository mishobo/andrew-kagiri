package com.school.web;

import com.school.security.AppUserDetails;
import com.school.service.comms.SmsService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Exposes the logged-in user and header data (school name/code, SMS balance)
 * to every template. The SMS balance is the per-school cached provider
 * balance — refreshed on demand from SMS Settings.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final SmsService smsService;

    public GlobalModelAdvice(SmsService smsService) {
        this.smsService = smsService;
    }

    @ModelAttribute("currentUser")
    public AppUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            return user;
        }
        return null;
    }

    @ModelAttribute("smsBalance")
    public Integer smsBalance() {
        AppUserDetails user = currentUser();
        if (user == null) {
            return 0;
        }
        return smsService.cachedBalance(user.getSchoolId());
    }
}
