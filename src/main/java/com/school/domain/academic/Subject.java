package com.school.domain.academic;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "subjects")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Subject extends TenantEntity {

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 20)
    private String code;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
