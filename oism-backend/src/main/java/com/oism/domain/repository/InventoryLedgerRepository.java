package com.oism.domain.repository;

import com.oism.domain.model.InventoryLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** CÃƒÂ¡Ã‚Â»Ã¢â‚¬Ëœ tÃƒÆ’Ã‚Â¬nh extends Repository (khÃƒÆ’Ã‚Â´ng phÃƒÂ¡Ã‚ÂºÃ‚Â£i JpaRepository) => KHÃƒÆ’Ã¢â‚¬ÂNG cÃƒÆ’Ã‚Â³ delete/update. ChÃƒÂ¡Ã‚Â»Ã¢â‚¬Â° save (insert) vÃƒÆ’Ã‚Â  Ãƒâ€žÃ¢â‚¬ËœÃƒÂ¡Ã‚Â»Ã‚Âc. */
public interface InventoryLedgerRepository extends Repository<InventoryLedger, Long> {
    InventoryLedger save(InventoryLedger entry);

    @Query("select l from InventoryLedger l where l.tenantId = :t and (:b is null or l.branchId = :b) " +
           "and (:s is null or l.skuId = :s) order by l.createdAt desc, l.id desc")
    Page<InventoryLedger> search(@Param("t") Long tenantId, @Param("b") Long branchId,
                                 @Param("s") Long skuId, Pageable pageable);
}
