package com.oism.domain.model;

import com.oism.infrastructure.persistence.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

import java.util.UUID;

@MappedSuperclass
@Getter
@Setter
public abstract class TenantAwareEntity {
    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @PrePersist
    protected void assignTenantIfMissing() {
        if (this.tenantId == null && TenantContext.get() != null) {
            this.tenantId = TenantContext.get();
        }
    }
}