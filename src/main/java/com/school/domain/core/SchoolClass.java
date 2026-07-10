package com.school.domain.core;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "classes")
@Filter(name = TenantEntity.TENANT_FILTER)
public class SchoolClass extends TenantEntity {

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "level_order", nullable = false)
    private int levelOrder;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getLevelOrder() { return levelOrder; }
    public void setLevelOrder(int levelOrder) { this.levelOrder = levelOrder; }
}
