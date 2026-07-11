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

public final class PayTypes {

    private PayTypes() {
    }

    @Entity(name = "AllowanceType")
    @Table(name = "allowance_types")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class AllowanceType extends TenantEntity {

        @Column(nullable = false, length = 100)
        private String name;

        @Column(nullable = false)
        private boolean taxable = true;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isTaxable() { return taxable; }
        public void setTaxable(boolean taxable) { this.taxable = taxable; }
    }

    @Entity(name = "DeductionType")
    @Table(name = "deduction_types")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class DeductionType extends TenantEntity {

        @Column(nullable = false, length = 100)
        private String name;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Entity(name = "StaffAllowance")
    @Table(name = "staff_allowances")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class StaffAllowance extends TenantEntity {

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "staff_id")
        private Staff staff;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "allowance_type_id")
        private AllowanceType type;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal amount;

        public Staff getStaff() { return staff; }
        public void setStaff(Staff staff) { this.staff = staff; }
        public AllowanceType getType() { return type; }
        public void setType(AllowanceType type) { this.type = type; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
    }

    @Entity(name = "StaffDeduction")
    @Table(name = "staff_deductions")
    @Filter(name = TenantEntity.TENANT_FILTER)
    public static class StaffDeduction extends TenantEntity {

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "staff_id")
        private Staff staff;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "deduction_type_id")
        private DeductionType type;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal amount;

        public Staff getStaff() { return staff; }
        public void setStaff(Staff staff) { this.staff = staff; }
        public DeductionType getType() { return type; }
        public void setType(DeductionType type) { this.type = type; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
    }
}
