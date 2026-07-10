package com.school.domain.core;

import com.school.config.TenantContext;
import com.school.config.TenantIdResolver;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

/**
 * Base class for every tenant-scoped entity. Declares the auto-enabled
 * Hibernate tenant filter; note that {@code @Filter} is NOT inherited from a
 * mapped superclass, so every concrete subclass MUST also declare
 * {@code @Filter(name = TenantEntity.TENANT_FILTER)} on the class itself.
 *
 * The filter parameter is resolved per-session from {@link TenantContext} and
 * fails closed: touching a tenant entity with no tenant bound throws.
 */
@MappedSuperclass
@FilterDef(name = TenantEntity.TENANT_FILTER,
        defaultCondition = "school_id = :schoolId",
        parameters = @ParamDef(name = "schoolId", type = Long.class, resolver = TenantIdResolver.class),
        autoEnabled = true,
        applyToLoadByKey = true)
public abstract class TenantEntity extends BaseEntity {

    public static final String TENANT_FILTER = "tenantFilter";

    @Column(name = "school_id", nullable = false, updatable = false)
    private Long schoolId;

    @PrePersist
    void applyTenant() {
        if (schoolId == null) {
            schoolId = TenantContext.require();
        }
    }

    public Long getSchoolId() {
        return schoolId;
    }

    public void setSchoolId(Long schoolId) {
        this.schoolId = schoolId;
    }
}
