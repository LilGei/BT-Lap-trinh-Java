package com.oism.domain.repository;

import com.oism.domain.model.ProductVariant;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    boolean existsBySkuCodeIgnoreCase(String skuCode);

    List<ProductVariant> findByProductId(UUID productId);

    List<ProductVariant> findByProductIdIn(Collection<UUID> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findForUpdate(@Param("id") UUID id);

    @Query("""
        SELECT v FROM ProductVariant v
        WHERE (:q IS NULL OR :q = '' OR LOWER(v.skuCode) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(v.color, '')) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(v.size, '')) LIKE LOWER(CONCAT('%', :q, '%')))
          AND (:active IS NULL OR (LOWER(:active) = 'true' AND v.active = true) OR (LOWER(:active) = 'false' AND v.active = false))
        """)
    Page<ProductVariant> search(@Param("q") String q, @Param("active") String active, Pageable pageable);
}