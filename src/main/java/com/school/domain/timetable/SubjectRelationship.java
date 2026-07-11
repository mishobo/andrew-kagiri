package com.school.domain.timetable;

import com.school.domain.academic.Subject;
import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "subject_relationships")
@Filter(name = TenantEntity.TENANT_FILTER)
public class SubjectRelationship extends TenantEntity {

    public enum Type { MUST_NOT, MUST }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_a_id")
    private Subject subjectA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_b_id")
    private Subject subjectB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Type type = Type.MUST_NOT;

    public Subject getSubjectA() { return subjectA; }
    public void setSubjectA(Subject subjectA) { this.subjectA = subjectA; }
    public Subject getSubjectB() { return subjectB; }
    public void setSubjectB(Subject subjectB) { this.subjectB = subjectB; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
}
