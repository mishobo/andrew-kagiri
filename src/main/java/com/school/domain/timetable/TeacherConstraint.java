package com.school.domain.timetable;

import com.school.domain.core.TenantEntity;
import com.school.domain.staff.Staff;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

/** A slot in which the teacher is unavailable. */
@Entity
@Table(name = "teacher_constraints")
@Filter(name = TenantEntity.TENANT_FILTER)
public class TeacherConstraint extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id")
    private Staff teacher;

    @Column(nullable = false, length = 3)
    private String day;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "period_id")
    private Period period;

    public Staff getTeacher() { return teacher; }
    public void setTeacher(Staff teacher) { this.teacher = teacher; }
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
    public Period getPeriod() { return period; }
    public void setPeriod(Period period) { this.period = period; }
}
