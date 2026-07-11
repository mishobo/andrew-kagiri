package com.school.domain.payroll;

import com.school.domain.core.TenantEntity;
import com.school.domain.staff.Staff;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;

@Entity
@Table(name = "staff_pay_profiles")
@Filter(name = TenantEntity.TENANT_FILTER)
public class StaffPayProfile extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "staff_id")
    private Staff staff;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @Column(name = "kra_pin", length = 20)
    private String kraPin;

    @Column(name = "nssf_no", length = 30)
    private String nssfNo;

    @Column(name = "shif_no", length = 30)
    private String shifNo;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "bank_account", length = 40)
    private String bankAccount;

    @Column(name = "pension_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal pensionRate = BigDecimal.ZERO;

    @Column(name = "insurance_premium", nullable = false, precision = 12, scale = 2)
    private BigDecimal insurancePremium = BigDecimal.ZERO;

    public Staff getStaff() { return staff; }
    public void setStaff(Staff staff) { this.staff = staff; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public void setBasicSalary(BigDecimal basicSalary) { this.basicSalary = basicSalary; }
    public String getKraPin() { return kraPin; }
    public void setKraPin(String kraPin) { this.kraPin = kraPin; }
    public String getNssfNo() { return nssfNo; }
    public void setNssfNo(String nssfNo) { this.nssfNo = nssfNo; }
    public String getShifNo() { return shifNo; }
    public void setShifNo(String shifNo) { this.shifNo = shifNo; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getBankAccount() { return bankAccount; }
    public void setBankAccount(String bankAccount) { this.bankAccount = bankAccount; }
    public BigDecimal getPensionRate() { return pensionRate; }
    public void setPensionRate(BigDecimal pensionRate) { this.pensionRate = pensionRate; }
    public BigDecimal getInsurancePremium() { return insurancePremium; }
    public void setInsurancePremium(BigDecimal insurancePremium) { this.insurancePremium = insurancePremium; }
}
