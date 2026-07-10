package com.school.dto.core;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class OnboardingForm {

    @NotBlank(message = "School name is required")
    @Size(max = 150)
    private String schoolName;

    @NotBlank(message = "School code is required")
    @Pattern(regexp = "[A-Za-z0-9-]{2,20}", message = "Code must be 2–20 letters, digits or dashes")
    private String schoolCode;

    @Size(max = 80)
    private String county;

    @Size(max = 30)
    private String schoolPhone;

    @NotBlank(message = "Administrator name is required")
    @Size(max = 150)
    private String adminName;

    @NotBlank(message = "Administrator email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 150)
    private String adminEmail;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
    private String adminPassword;

    public String getSchoolName() { return schoolName; }
    public void setSchoolName(String schoolName) { this.schoolName = schoolName; }
    public String getSchoolCode() { return schoolCode; }
    public void setSchoolCode(String schoolCode) { this.schoolCode = schoolCode; }
    public String getCounty() { return county; }
    public void setCounty(String county) { this.county = county; }
    public String getSchoolPhone() { return schoolPhone; }
    public void setSchoolPhone(String schoolPhone) { this.schoolPhone = schoolPhone; }
    public String getAdminName() { return adminName; }
    public void setAdminName(String adminName) { this.adminName = adminName; }
    public String getAdminEmail() { return adminEmail; }
    public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
    public String getAdminPassword() { return adminPassword; }
    public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
}
