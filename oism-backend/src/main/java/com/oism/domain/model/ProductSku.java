package com.oism.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "product_skus")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductSku {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "sku_code")
    private String skuCode;

    private String name;

    @Column(name = "average_cost", precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal averageCost = BigDecimal.ZERO;

    public BigDecimal getCurrentAverageCost() { return averageCost; }
    public void setCurrentAverageCost(BigDecimal cost) { this.averageCost = cost; }
    public BigDecimal getCostPrice() { return averageCost; }
    public void setCostPrice(BigDecimal cost) { this.averageCost = cost; }
}