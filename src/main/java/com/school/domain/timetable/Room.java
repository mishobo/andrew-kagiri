package com.school.domain.timetable;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "rooms")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Room extends TenantEntity {

    @Column(nullable = false, length = 60)
    private String name;

    private Integer capacity;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
}
