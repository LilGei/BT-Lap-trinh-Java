package com.oism.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_variants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariant extends TenantAwareEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sku_code", nullable = false)
    private String skuCode;

    private String color;

    private String size;

    @Column(name = "current_average_cost", nullable = false)
    @Builder.Default
    private BigDecimal currentAverageCost = BigDecimal.ZERO;

    @Column(name = "retail_price", nullable = false)
    @Builder.Default
    private BigDecimal retailPrice = BigDecimal.ZERO;

    @Column(name = "wholesale_price", nullable = false)
    @Builder.Default
    private BigDecimal wholesalePrice = BigDecimal.ZERO;

    @Column(name = "reorder_threshold", nullable = false)
    @Builder.Default
    private BigDecimal reorderThreshold = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
    }
}