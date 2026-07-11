package com.school.domain.payroll;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_settings")
@Filter(name = TenantEntity.TENANT_FILTER)
public class PayrollSettings extends TenantEntity {

    @Column(name = "payslip_prefix", nullable = false, length = 10)
    private String payslipPrefix = "PSL";

    @Column(name = "kra_pin", length = 20)
    private String kraPin;

    @Column(name = "nssf_employer_no", length = 30)
    private String nssfEmployerNo;

    @Column(name = "shif_employer_no", length = 30)
    private String shifEmployerNo;

    private String address;

    @Column(name = "personal_relief", nullable = false, precision = 10, scale = 2)
    private BigDecimal personalRelief = BigDecimal.valueOf(2400);

    @Column(name = "insurance_relief_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal insuranceReliefRate = BigDecimal.valueOf(15);

    @Column(name = "insurance_relief_cap", nullable = false, precision = 10, scale = 2)
    private BigDecimal insuranceReliefCap = BigDecimal.valueOf(5000);

    @Column(name = "auto_approve", nullable = false)
    private boolean autoApprove;

    public String getPayslipPrefix() { return payslipPrefix; }
    public void setPayslipPrefix(String payslipPrefix) { this.payslipPrefix = payslipPrefix; }
    public String getKraPin() { return kraPin; }
    public void setKraPin(String kraPin) { this.kraPin = kraPin; }
    public String getNssfEmployerNo() { return nssfEmployerNo; }
    public void setNssfEmployerNo(String nssfEmployerNo) { this.nssfEmployerNo = nssfEmployerNo; }
    public String getShifEmployerNo() { return shifEmployerNo; }
    public void setShifEmployerNo(String shifEmployerNo) { this.shifEmployerNo = shifEmployerNo; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public BigDecimal getPersonalRelief() { return personalRelief; }
    public void setPersonalRelief(BigDecimal personalRelief) { this.personalRelief = personalRelief; }
    public BigDecimal getInsuranceReliefRate() { return insuranceReliefRate; }
    public void setInsuranceReliefRate(BigDecimal insuranceReliefRate) { this.insuranceReliefRate = insuranceReliefRate; }
    public BigDecimal getInsuranceReliefCap() { return insuranceReliefCap; }
    public void setInsuranceReliefCap(BigDecimal insuranceReliefCap) { this.insuranceReliefCap = insuranceReliefCap; }
    public boolean isAutoApprove() { return autoApprove; }
    public void setAutoApprove(boolean autoApprove) { this.autoApprove = autoApprove; }
}
