package com.school.config;

/**
 * Holds the current school (tenant) id for the duration of a request or job.
 * Populated by {@link SchoolTenantFilter} for web requests; background jobs and
 * seeders must set it explicitly and clear it when done.
 */
public final class TenantContext {

    private static final ThreadLocal<Long> CURRENT_SCHOOL = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long schoolId) {
        CURRENT_SCHOOL.set(schoolId);
    }

    public static Long get() {
        return CURRENT_SCHOOL.get();
    }

    public static Long require() {
        Long id = CURRENT_SCHOOL.get();
        if (id == null) {
            throw new IllegalStateException("No tenant (school) bound to current thread");
        }
        return id;
    }

    public static void clear() {
        CURRENT_SCHOOL.remove();
    }
}
