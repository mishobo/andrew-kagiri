package com.school.config;

import java.util.function.Supplier;

/**
 * Supplies the current tenant id to the auto-enabled Hibernate filter declared
 * on {@link com.school.domain.core.TenantEntity}. Instantiated by Hibernate.
 */
public class TenantIdResolver implements Supplier<Long> {

    @Override
    public Long get() {
        return TenantContext.require();
    }
}
