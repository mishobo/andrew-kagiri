package com.school.domain.finance;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "ledger_accounts")
@Filter(name = TenantEntity.TENANT_FILTER)
public class LedgerAccount extends TenantEntity {

    public enum Type { INCOME, EXPENSE, ASSET, LIABILITY, EQUITY }

    @Column(nullable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Type type;

    @Column(nullable = false)
    private boolean system;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public boolean isSystem() { return system; }
    public void setSystem(boolean system) { this.system = system; }
}
