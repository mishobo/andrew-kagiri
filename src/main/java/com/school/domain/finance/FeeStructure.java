package com.school.domain.finance;

import com.school.domain.core.SchoolClass;
import com.school.domain.core.Term;
import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;

@Entity
@Table(name = "fee_structures")
@Filter(name = TenantEntity.TENANT_FILTER)
public class FeeStructure extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id")
    private Term term;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "votehead_id")
    private FeeVotehead votehead;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    public SchoolClass getSchoolClass() { return schoolClass; }
    public void setSchoolClass(SchoolClass schoolClass) { this.schoolClass = schoolClass; }
    public Term getTerm() { return term; }
    public void setTerm(Term term) { this.term = term; }
    public FeeVotehead getVotehead() { return votehead; }
    public void setVotehead(FeeVotehead votehead) { this.votehead = votehead; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
