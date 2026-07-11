package com.school.domain.finance;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "fee_voteheads")
@Filter(name = TenantEntity.TENANT_FILTER)
public class FeeVotehead extends TenantEntity {

    public enum AppliesTo { ALL, BOARDING, DAY }

    public static final String BALANCE_BF = "Balance B/F";

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int priority = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to", nullable = false, length = 15)
    private AppliesTo appliesTo = AppliesTo.ALL;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean system;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public AppliesTo getAppliesTo() { return appliesTo; }
    public void setAppliesTo(AppliesTo appliesTo) { this.appliesTo = appliesTo; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isSystem() { return system; }
    public void setSystem(boolean system) { this.system = system; }
}
