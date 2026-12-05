package com.oism.infrastructure.persistence;

import java.util.UUID;

public final class TenantContext {
    public static final UUID NO_TENANT = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID tenantId) {
        if (tenantId == null) CURRENT.remove();
        else CURRENT.set(tenantId);
    }

    public static UUID get() {
        return CURRENT.get();
    }

    public static UUID require() {
        UUID id = CURRENT.get();
        if (id == null) {
            throw new IllegalStateException("Tenant context is required");
        }
        return id;
    }

    public static void setTenantId(Long tenantId) {
        if (tenantId == null) TENANT_ID.remove();
        else TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    public static void setUserId(Long userId) {
        if (userId == null) USER_ID.remove();
        else USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static void clear() {
        CURRENT.remove();
        TENANT_ID.remove();
        USER_ID.remove();
    }
}