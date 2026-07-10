package com.school.domain.core;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "academic_years")
@Filter(name = TenantEntity.TENANT_FILTER)
public class AcademicYear extends TenantEntity {

    @Column(nullable = false)
    private int year;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public boolean isCurrent() { return current; }
    public void setCurrent(boolean current) { this.current = current; }
}
