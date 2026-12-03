package com.oism.application.service;

import com.oism.application.dto.AuthUser.*;
import com.oism.application.dto.InventoryDtos.*;

import com.oism.domain.enums.DocStatus;
import com.oism.domain.enums.LedgerReason;
import com.oism.domain.enums.LedgerType;
import com.oism.domain.model.Branch;
import com.oism.domain.model.StockTransfer;
import com.oism.domain.model.StockTransferItem;

import com.oism.infrastructure.persistence.TenantContext;
import com.oism.domain.repository.StockTransferRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** FR-INV-03: DRAFT -> IN_TRANSIT (xuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¥t ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“i ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âng) -> RECEIVED (xÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­n nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p). GiÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“n khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢i khi ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“iÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âu chuyÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢n. */
@Service
public class StockTransferService {
    private static final String REF = "STOCK_TRANSFER";
    private final StockTransferRepository repo;
    private final LedgerService ledger;
    private final CogsService cogs;

    public StockTransferService(StockTransferRepository repo, LedgerService ledger, CogsService cogs) {
        this.repo = repo; this.ledger = ledger; this.cogs = cogs;
    }

    @Transactional
    public StockTransfer create(TransferReq req) {
        Long tenantId = TenantContext.getTenantId();
        if (req.fromBranchId() == null || req.toBranchId() == null || req.fromBranchId().equals(req.toBranchId()))
            throw new IllegalArgumentException("Source and destination branch must differ");
        if (req.items() == null || req.items().isEmpty()) throw new IllegalArgumentException("Transfer has no items");
        StockTransfer t = new StockTransfer();
        t.setTenantId(tenantId); t.setFromBranchId(req.fromBranchId()); t.setToBranchId(req.toBranchId());
        t.setNote(req.note()); t.setCreatedBy(TenantContext.getUserId());
        for (TransferItemReq i : req.items()) {
            if (i.quantity() <= 0) throw new IllegalArgumentException("quantity must be > 0");
            cogs.requireSku(tenantId, i.skuId());
            StockTransferItem it = new StockTransferItem();
            it.setSkuId(i.skuId()); it.setQuantity(i.quantity());
            t.addItem(it);
        }
        return repo.save(t);
    }

    /** BÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºc 1: trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â« kho nguÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn (OUT), hÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â ng ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ang ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“i ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âng. */
    @Transactional
    public StockTransfer dispatch(Long id) {
        StockTransfer t = load(id);
        require(t, DocStatus.DRAFT);
        for (StockTransferItem i : sorted(t))
            ledger.record(t.getTenantId(), t.getFromBranchId(), i.getSkuId(), LedgerType.OUT, LedgerReason.TRANSFER_OUT,
                    i.getQuantity(), REF, t.getId(), TenantContext.getUserId());
        t.setStatus(DocStatus.IN_TRANSIT); t.setDispatchedAt(Instant.now());
        return t;
    }

    /** BÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºc 2: chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â­ch xÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­n => cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ng kho ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â­ch (IN). */
    @Transactional
    public StockTransfer receive(Long id) {
        StockTransfer t = load(id);
        require(t, DocStatus.IN_TRANSIT);
        for (StockTransferItem i : sorted(t))
            ledger.record(t.getTenantId(), t.getToBranchId(), i.getSkuId(), LedgerType.IN, LedgerReason.TRANSFER_IN,
                    i.getQuantity(), REF, t.getId(), TenantContext.getUserId());
        t.setStatus(DocStatus.RECEIVED); t.setReceivedAt(Instant.now());
        return t;
    }

    /** HuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â·: DRAFT thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢i trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ng thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡i; IN_TRANSIT thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬ ghi bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âºt toÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ (IN) trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ hÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â ng vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â kho nguÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn. */
    @Transactional
    public StockTransfer cancel(Long id) {
        StockTransfer t = load(id);
        if (t.getStatus() == DocStatus.IN_TRANSIT) {
            for (StockTransferItem i : sorted(t))
                ledger.record(t.getTenantId(), t.getFromBranchId(), i.getSkuId(), LedgerType.IN, LedgerReason.TRANSFER_RETURN,
                        i.getQuantity(), REF, t.getId(), TenantContext.getUserId());
        } else require(t, DocStatus.DRAFT);
        t.setStatus(DocStatus.CANCELLED);
        return t;
    }

    @Transactional(readOnly = true)
    public List<StockTransfer> list() { return repo.findByTenantIdOrderByCreatedAtDesc(TenantContext.getTenantId()); }

    @Transactional(readOnly = true)
    public StockTransfer get(Long id) {
        return repo.findByIdAndTenantId(id, TenantContext.getTenantId()).orElseThrow(() -> new EntityNotFoundException("Transfer " + id));
    }

    private StockTransfer load(Long id) {
        return repo.findForUpdate(id, TenantContext.getTenantId()).orElseThrow(() -> new EntityNotFoundException("Transfer " + id));
    }
    private void require(StockTransfer t, DocStatus s) {
        if (t.getStatus() != s) throw new IllegalStateException("Transfer is " + t.getStatus() + ", expected " + s);
    }
    private List<StockTransferItem> sorted(StockTransfer t) {
        return t.getItems().stream().sorted(Comparator.comparing(StockTransferItem::getSkuId)).toList();
    }
}
