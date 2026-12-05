package com.oism.application.service;

import com.oism.application.dto.AuthUser.*;

import com.oism.domain.enums.LedgerReason;
import com.oism.domain.enums.LedgerType;
import com.oism.domain.exception.OutOfStockException;
import com.oism.domain.model.Branch;
import com.oism.domain.model.BranchInventory;
import com.oism.domain.model.InventoryLedger;

import com.oism.domain.repository.BranchInventoryRepository;
import com.oism.domain.repository.InventoryLedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢ng DUY NHÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¤T thay ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢i on_hand. MÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi thay ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢i = 1 dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²ng INSERT vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â o inventory_ledger
 * (kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¨m balance_after) vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­t cache on_hand trong cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng transaction, dÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi khoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ FOR UPDATE.
 * BE3 (POS/Order) cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ gÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi record(...) khi Confirmed ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ ghi bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âºt toÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n SALE.
 */
@Service
public class LedgerService {
    private final BranchInventoryRepository inventoryRepo;
    private final InventoryLedgerRepository ledgerRepo;

    public LedgerService(BranchInventoryRepository inventoryRepo, InventoryLedgerRepository ledgerRepo) {
        this.inventoryRepo = inventoryRepo; this.ledgerRepo = ledgerRepo;
    }

    /** KhoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²ng tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn kho (tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡o nÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿u chÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°a cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³) vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â. */
    @Transactional
    public BranchInventory lockInventory(Long tenantId, Long branchId, Long skuId) {
        inventoryRepo.insertIfAbsent(tenantId, branchId, skuId);   // idempotent, khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã¢â‚¬Âi khi ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ua nhau
        return inventoryRepo.findForUpdate(tenantId, branchId, skuId)
                .orElseThrow(() -> new IllegalStateException("Inventory row missing"));
    }

    @Transactional
    public InventoryLedger record(Long tenantId, Long branchId, Long skuId, LedgerType type, LedgerReason reason,
                                  int quantity, String refType, Long refId, Long userId) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
        BranchInventory inv = lockInventory(tenantId, branchId, skuId);

        int newOnHand = type == LedgerType.IN ? inv.getOnHand() + quantity : inv.getOnHand() - quantity;
        if (type == LedgerType.OUT) {
            // KiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢m kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âª ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c phÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â©p hÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿m thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â±c tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿; cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²n lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡i khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c xuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ng dÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§n ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ reserved.
            int floor = reason == LedgerReason.STOCKTAKE_ADJUST ? 0 : inv.getReserved();
            if (newOnHand < floor)
                throw new OutOfStockException("Insufficient stock for SKU " + skuId + " at branch " + branchId
                        + ": available=" + inv.getAvailable() + ", requested=" + quantity);
        }
        inv.setOnHand(newOnHand);
        return ledgerRepo.save(InventoryLedger.of(tenantId, branchId, skuId, type, reason,
                quantity, newOnHand, refType, refId, userId));
    }

    @Transactional(readOnly = true)
    public Page<InventoryLedger> search(Long tenantId, Long branchId, Long skuId, Pageable pageable) {
        return ledgerRepo.search(tenantId, branchId, skuId, pageable);
    }
}
