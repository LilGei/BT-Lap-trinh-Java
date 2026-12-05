package com.oism.application.service;

import com.oism.application.dto.AuthUser.*;

import com.oism.domain.model.ProductSku;
import com.oism.domain.model.Tenant;

import com.oism.domain.repository.BranchInventoryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class CogsService {
    private final EntityManager em;
    private final BranchInventoryRepository inventoryRepo;

    public CogsService(EntityManager em, BranchInventoryRepository inventoryRepo) {
        this.em = em; this.inventoryRepo = inventoryRepo;
    }

    /** KiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢m tra SKU thuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢c tenant. */
    @Transactional(readOnly = true)
    public ProductSku requireSku(Long tenantId, Long skuId) {
        ProductSku sku = em.find(ProductSku.class, skuId);
        if (sku == null || !tenantId.equals(sku.getTenantId()))
            throw new EntityNotFoundException("SKU not found: " + skuId);
        return sku;
    }

    /**
     * TÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â­nh lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡i giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“n bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬nh quÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢n gia quyÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Ân. PHÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¢I gÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi TRÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â¯ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¡C khi ghi sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢ cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡i IN
     * (vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬ OldStock lÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn trÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºc nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p, tÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â­nh trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âªn toÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â n bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a tenant).
     * KhoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²ng SKU (FOR UPDATE) ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ 2 phiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿u nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œng thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng ghi ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¨ giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“n cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a nhau.
     */
    @Transactional
    public BigDecimal recalculateOnReceipt(Long tenantId, Long skuId, int importQty, BigDecimal importPrice) {
        ProductSku sku = em.find(ProductSku.class, skuId, LockModeType.PESSIMISTIC_WRITE);
        if (sku == null || !tenantId.equals(sku.getTenantId()))
            throw new EntityNotFoundException("SKU not found: " + skuId);
        int oldStock = inventoryRepo.sumOnHand(tenantId, skuId);
        BigDecimal newCost = CogsCalculator.weightedAverage(oldStock, sku.getCostPrice(), importQty, importPrice);
        sku.setCostPrice(newCost);
        return newCost;
    }
}
