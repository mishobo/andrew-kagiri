package com.school.domain.staff;

import com.school.domain.core.TenantEntity;
import com.school.domain.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "staff")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Staff extends TenantEntity {

    public enum EmploymentType { TEACHING, NON_TEACHING }

    public enum Status { ACTIVE, FORMER }

    public static final List<String> ROLES = List.of(
            "Director / Principal", "Deputy Principal / Manager", "Dean of Studies",
            "Teacher", "Secretary", "Accountant", "Librarian", "Head Cook", "Cook",
            "Driver", "Watchman", "Groundsman");

    @Column(name = "id_passport", nullable = false, length = 30)
    private String idPassport;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Student.Gender gender;

    @Column(name = "staff_role", nullable = false, length = 60)
    private String staffRole = "Teacher";

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 15)
    private EmploymentType employmentType = EmploymentType.TEACHING;

    @Column(length = 30)
    private String phone;

    @Column(length = 150)
    private String email;

    @Column(name = "tsc_no", length = 30)
    private String tscNo;

    @Column(name = "hire_date")
    private LocalDate hireDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Status status = Status.ACTIVE;

    @Column(name = "exit_date")
    private LocalDate exitDate;

    @Column(name = "exit_remarks")
    private String exitRemarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String initials() {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    public String getIdPassport() { return idPassport; }
    public void setIdPassport(String idPassport) { this.idPassport = idPassport; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Student.Gender getGender() { return gender; }
    public void setGender(Student.Gender gender) { this.gender = gender; }
    public String getStaffRole() { return staffRole; }
    public void setStaffRole(String staffRole) { this.staffRole = staffRole; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmploymentType employmentType) { this.employmentType = employmentType; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTscNo() { return tscNo; }
    public void setTscNo(String tscNo) { this.tscNo = tscNo; }
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDate getExitDate() { return exitDate; }
    public void setExitDate(LocalDate exitDate) { this.exitDate = exitDate; }
    public String getExitRemarks() { return exitRemarks; }
    public void setExitRemarks(String exitRemarks) { this.exitRemarks = exitRemarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
