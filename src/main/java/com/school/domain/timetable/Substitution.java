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

import java.time.LocalDate;

@Entity
@Table(name = "substitutions")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Substitution extends TenantEntity {

    @Column(nullable = false)
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id")
    private TimetableSlot slot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "substitute_teacher_id")
    private Staff substituteTeacher;

    private String remarks;

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public TimetableSlot getSlot() { return slot; }
    public void setSlot(TimetableSlot slot) { this.slot = slot; }
    public Staff getSubstituteTeacher() { return substituteTeacher; }
    public void setSubstituteTeacher(Staff substituteTeacher) { this.substituteTeacher = substituteTeacher; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
