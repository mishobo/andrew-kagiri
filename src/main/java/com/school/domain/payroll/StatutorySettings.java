package com.school.domain.payroll;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;

public final class StatutorySettings {

    private StatutorySettings() {
    }

    @Entity(name = "NssfSettings")
    @Table(name = "nssf_settings")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class Nssf extends TenantEntity {

        @Column(nullable = false, precision = 5, scale = 2)
        private BigDecimal rate = BigDecimal.valueOf(6);

        @Column(name = "lower_limit", nullable = false, precision = 12, scale = 2)
        private BigDecimal lowerLimit = BigDecimal.valueOf(8000);

        @Column(name = "upper_limit", nullable = false, precision = 12, scale = 2)
        private BigDecimal upperLimit = BigDecimal.valueOf(72000);

        public BigDecimal getRate() { return rate; }
        public void setRate(BigDecimal rate) { this.rate = rate; }
        public BigDecimal getLowerLimit() { return lowerLimit; }
        public void setLowerLimit(BigDecimal lowerLimit) { this.lowerLimit = lowerLimit; }
        public BigDecimal getUpperLimit() { return upperLimit; }
        public void setUpperLimit(BigDecimal upperLimit) { this.upperLimit = upperLimit; }
    }

    @Entity(name = "ShifSettings")
    @Table(name = "shif_settings")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class Shif extends TenantEntity {

        @Column(nullable = false, precision = 5, scale = 2)
        private BigDecimal rate = BigDecimal.valueOf(2.75);

        @Column(name = "min_amount", nullable = false, precision = 10, scale = 2)
        private BigDecimal minAmount = BigDecimal.valueOf(300);

        public BigDecimal getRate() { return rate; }
        public void setRate(BigDecimal rate) { this.rate = rate; }
        public BigDecimal getMinAmount() { return minAmount; }
        public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }
    }

    @Entity(name = "HousingLevySettings")
    @Table(name = "housing_levy_settings")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class HousingLevy extends TenantEntity {

        @Column(name = "employee_rate", nullable = false, precision = 5, scale = 2)
        private BigDecimal employeeRate = BigDecimal.valueOf(1.5);

        @Column(name = "employer_rate", nullable = false, precision = 5, scale = 2)
        private BigDecimal employerRate = BigDecimal.valueOf(1.5);

        public BigDecimal getEmployeeRate() { return employeeRate; }
        public void setEmployeeRate(BigDecimal employeeRate) { this.employeeRate = employeeRate; }
        public BigDecimal getEmployerRate() { return employerRate; }
        public void setEmployerRate(BigDecimal employerRate) { this.employerRate = employerRate; }
    }

    @Entity(name = "PensionSettings")
    @Table(name = "pension_settings")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class Pension extends TenantEntity {

        @Column(name = "default_rate", nullable = false, precision = 5, scale = 2)
        private BigDecimal defaultRate = BigDecimal.ZERO;

        @Column(name = "max_deductible", nullable = false, precision = 12, scale = 2)
        private BigDecimal maxDeductible = BigDecimal.valueOf(30000);

        @Column(name = "fund_name", length = 120)
        private String fundName;

        public BigDecimal getDefaultRate() { return defaultRate; }
        public void setDefaultRate(BigDecimal defaultRate) { this.defaultRate = defaultRate; }
        public BigDecimal getMaxDeductible() { return maxDeductible; }
        public void setMaxDeductible(BigDecimal maxDeductible) { this.maxDeductible = maxDeductible; }
        public String getFundName() { return fundName; }
        public void setFundName(String fundName) { this.fundName = fundName; }
    }
}
