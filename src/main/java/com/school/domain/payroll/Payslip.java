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
@Table(name = "payslips")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Payslip extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id")
    private PayrollRun run;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "staff_id")
    private Staff staff;

    @Column(name = "payslip_no", nullable = false, length = 30)
    private String payslipNo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal basic;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal gross;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal nssf = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal shif = BigDecimal.ZERO;

    @Column(name = "housing_levy", nullable = false, precision = 12, scale = 2)
    private BigDecimal housingLevy = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal pension = BigDecimal.ZERO;

    @Column(name = "taxable_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxablePay = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal paye = BigDecimal.ZERO;

    @Column(name = "other_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal otherDeductions = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal net;

    public BigDecimal totalDeductions() {
        return nssf.add(shif).add(housingLevy).add(pension).add(paye).add(otherDeductions);
    }

    public PayrollRun getRun() { return run; }
    public void setRun(PayrollRun run) { this.run = run; }
    public Staff getStaff() { return staff; }
    public void setStaff(Staff staff) { this.staff = staff; }
    public String getPayslipNo() { return payslipNo; }
    public void setPayslipNo(String payslipNo) { this.payslipNo = payslipNo; }
    public BigDecimal getBasic() { return basic; }
    public void setBasic(BigDecimal basic) { this.basic = basic; }
    public BigDecimal getAllowances() { return allowances; }
    public void setAllowances(BigDecimal allowances) { this.allowances = allowances; }
    public BigDecimal getGross() { return gross; }
    public void setGross(BigDecimal gross) { this.gross = gross; }
    public BigDecimal getNssf() { return nssf; }
    public void setNssf(BigDecimal nssf) { this.nssf = nssf; }
    public BigDecimal getShif() { return shif; }
    public void setShif(BigDecimal shif) { this.shif = shif; }
    public BigDecimal getHousingLevy() { return housingLevy; }
    public void setHousingLevy(BigDecimal housingLevy) { this.housingLevy = housingLevy; }
    public BigDecimal getPension() { return pension; }
    public void setPension(BigDecimal pension) { this.pension = pension; }
    public BigDecimal getTaxablePay() { return taxablePay; }
    public void setTaxablePay(BigDecimal taxablePay) { this.taxablePay = taxablePay; }
    public BigDecimal getPaye() { return paye; }
    public void setPaye(BigDecimal paye) { this.paye = paye; }
    public BigDecimal getOtherDeductions() { return otherDeductions; }
    public void setOtherDeductions(BigDecimal otherDeductions) { this.otherDeductions = otherDeductions; }
    public BigDecimal getNet() { return net; }
    public void setNet(BigDecimal net) { this.net = net; }
}
