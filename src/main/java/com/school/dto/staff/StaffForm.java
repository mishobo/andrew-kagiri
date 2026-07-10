package com.school.dto.staff;

import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class StaffForm {

    @NotBlank(message = "ID / Passport number is required")
    @Size(max = 30)
    private String idPassport;

    @NotBlank(message = "Name is required")
    @Size(max = 150)
    private String name;

    @NotNull(message = "Gender is required")
    private Student.Gender gender;

    @NotBlank(message = "Role is required")
    @Size(max = 60)
    private String staffRole = "Teacher";

    @NotNull
    private Staff.EmploymentType employmentType = Staff.EmploymentType.TEACHING;

    @Size(max = 30)
    private String phone;

    @Email(message = "Enter a valid email")
    @Size(max = 150)
    private String email;

    @Size(max = 30)
    private String tscNo;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hireDate;

    public String getIdPassport() { return idPassport; }
    public void setIdPassport(String idPassport) { this.idPassport = idPassport; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Student.Gender getGender() { return gender; }
    public void setGender(Student.Gender gender) { this.gender = gender; }
    public String getStaffRole() { return staffRole; }
    public void setStaffRole(String staffRole) { this.staffRole = staffRole; }
    public Staff.EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(Staff.EmploymentType employmentType) { this.employmentType = employmentType; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTscNo() { return tscNo; }
    public void setTscNo(String tscNo) { this.tscNo = tscNo; }
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
}
