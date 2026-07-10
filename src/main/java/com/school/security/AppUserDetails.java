package com.school.security;

import com.school.domain.core.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

/**
 * Session principal. Carries school identity so the header and tenant filter
 * never need a database round-trip.
 */
public class AppUserDetails implements UserDetails {

    private final Long userId;
    private final Long schoolId;
    private final String schoolName;
    private final String schoolCode;
    private final String displayName;
    private final String roleName;
    private final String roleDisplayName;
    private final String email;
    private final String passwordHash;
    private final boolean active;

    public AppUserDetails(User user) {
        this.userId = user.getId();
        this.schoolId = user.getSchool().getId();
        this.schoolName = user.getSchool().getName();
        this.schoolCode = user.getSchool().getCode();
        this.displayName = user.getName();
        this.roleName = user.getRole().getName();
        this.roleDisplayName = user.getRole().displayName();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.active = user.isActive();
    }

    @Override
    public List<GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + roleName));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    public Long getUserId() { return userId; }
    public Long getSchoolId() { return schoolId; }
    public String getSchoolName() { return schoolName; }
    public String getSchoolCode() { return schoolCode; }
    public String getDisplayName() { return displayName; }
    public String getRoleName() { return roleName; }
    public String getRoleDisplayName() { return roleDisplayName; }

    public String getInitials() {
        String[] parts = displayName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}
