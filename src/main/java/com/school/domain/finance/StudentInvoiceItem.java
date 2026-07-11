package com.school.domain.finance;

import com.school.domain.core.Term;
import com.school.domain.core.TenantEntity;
import com.school.domain.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_invoice_items")
@Filter(name = TenantEntity.TENANT_FILTER)
public class StudentInvoiceItem extends TenantEntity {

    public enum Source { STRUCTURE, ADJUSTMENT, BF }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id")
    private Term term;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "votehead_id")
    private FeeVotehead votehead;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Source source = Source.STRUCTURE;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Term getTerm() { return term; }
    public void setTerm(Term term) { this.term = term; }
    public FeeVotehead getVotehead() { return votehead; }
    public void setVotehead(FeeVotehead votehead) { this.votehead = votehead; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
