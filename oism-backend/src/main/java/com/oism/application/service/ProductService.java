package com.oism.application.service;

import com.oism.application.dto.AuthUser.*;
import com.oism.application.dto.CatalogDtos.*;

import com.oism.domain.enums.BarcodeType;
import com.oism.domain.model.Barcode;
import com.oism.domain.model.Brand;
import com.oism.domain.model.Category;
import com.oism.domain.model.Product;
import com.oism.domain.model.ProductVariant;
import com.oism.domain.model.Tenant;
import com.oism.domain.repository.BarcodeRepository;
import com.oism.domain.repository.BrandRepository;
import com.oism.domain.repository.CategoryRepository;
import com.oism.domain.repository.ProductRepository;
import com.oism.domain.repository.ProductVariantRepository;
import com.oism.infrastructure.persistence.TenantContextFilter;

import com.oism.domain.exception.BusinessException;
import com.oism.infrastructure.persistence.EntityLookup;
import com.oism.application.dto.PageDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * FR-PROD: sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â©m, biÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿n thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ SKU, mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ch, giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â»/bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n buÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´n, ngÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¡ng tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn.
 * Tenant isolation do Hibernate @TenantId ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£m bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£o (TenantContextFilter set tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â« JWT) - khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âc tenant thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§ cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng.
 * GiÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“n (currentAverageCost) KHÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã‚ÂNG sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â­a ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¸ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢y: chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â° phiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿u nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p hÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â ng (BE2) ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­t.
 */
@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final BarcodeRepository barcodes;
    private final CategoryRepository categories;
    private final BrandRepository brands;

    // ------------------------------------------------------------------ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âc

    @Transactional(readOnly = true)
    public PageDto<ProductDto> list(String q, int page, int size) {
        Pageable pg = PageRequest.of(Math.max(page, 0), PageDto.clampSize(size), Sort.by("name"));
        Page<Product> p = (q == null || q.isBlank())
                ? products.findAll(pg)
                : products.findByNameContainingIgnoreCase(q.trim(), pg);
        return new PageDto<>(toProductDtos(p.getContent()), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProductDto get(UUID id) {
        return toProductDtos(List.of(EntityLookup.require(products, id, "Product"))).get(0);
    }

    /** FR-POS-01: tÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬m theo tÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âªn / SKU / barcode, chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â° trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ SKU ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ang bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n. */
    @Transactional(readOnly = true)
    public PageDto<VariantDto> search(String q, int page, int size) {
        String needle = q == null ? "" : q.trim();
        Pageable pg = PageRequest.of(Math.max(page, 0), PageDto.clampSize(size));
        Page<ProductVariant> p = variants.search("%" + needle.toLowerCase(Locale.ROOT) + "%", needle, pg);
        return new PageDto<>(toVariantDtos(p.getContent()), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    /** QuÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â©t mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ch ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¸ POS. SKU ngÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â«ng bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n -> 409 ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ thu ngÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢n biÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿t lÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â½ do. */
    @Transactional(readOnly = true)
    public VariantDto findByBarcode(String code) {
        Barcode b = barcodes.findByCode(code.trim()).orElseThrow(() -> BusinessException.notFound("Barcode not found"));
        ProductVariant v = EntityLookup.require(variants, b.getSkuId(), "Variant");
        if (!v.isActive()) throw BusinessException.conflict("SKU is inactive");
        return toVariantDtos(List.of(v)).get(0);
    }

    // ------------------------------------------------------------------ sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â©m

    @Transactional
    public ProductDto create(ProductRequest r) {
        EntityLookup.require(categories, r.categoryId(), "Category");
        if (r.brandId() != null) EntityLookup.require(brands, r.brandId(), "Brand");
        ensureNoDuplicatesInRequest(r.variants());

        Product p = new Product();
        p.setName(r.name().trim());
        p.setDescription(blankToNull(r.description()));
        p.setCategoryId(r.categoryId());
        p.setBrandId(r.brandId());
        p.setHasVariants(r.variants().size() > 1 || r.variants().stream().anyMatch(ProductService::hasAttribute));
        p = products.save(p);

        for (VariantRequest vr : r.variants()) createVariant(p.getId(), vr);
        return get(p.getId());
    }

    @Transactional
    public ProductDto update(UUID id, ProductUpdateRequest r) {
        Product p = EntityLookup.require(products, id, "Product");
        EntityLookup.require(categories, r.categoryId(), "Category");
        if (r.brandId() != null) EntityLookup.require(brands, r.brandId(), "Brand");
        p.setName(r.name().trim());
        p.setDescription(blankToNull(r.description()));
        p.setCategoryId(r.categoryId());
        p.setBrandId(r.brandId());
        return get(id);
    }

    /** NgÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â«ng/mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¸ bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â©m kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â©o theo toÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â n bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ SKU cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§a nÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ POS khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§m. */
    @Transactional
    public ProductDto setActive(UUID id, boolean active) {
        Product p = EntityLookup.require(products, id, "Product");
        p.setActive(active);
        variants.findByProductId(id).forEach(v -> v.setActive(active));
        return get(id);
    }

    @Transactional
    public ProductDto addVariant(UUID productId, VariantRequest r) {
        Product p = EntityLookup.require(products, productId, "Product");
        createVariant(productId, r);
        if (!p.isHasVariants() && variants.findByProductId(productId).size() > 1) p.setHasVariants(true);
        return get(productId);
    }

    // ------------------------------------------------------------------ SKU: giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡, ngÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¡ng, trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ng thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡i

    @Transactional
    public VariantDto updatePrices(UUID variantId, PriceRequest r) {
        ProductVariant v = EntityLookup.require(variants, variantId, "Variant");
        v.setRetailPrice(r.retailPrice());
        v.setWholesalePrice(r.wholesalePrice());
        return toVariantDtos(List.of(v)).get(0);
    }

    @Transactional
    public VariantDto updateReorderThreshold(UUID variantId, BigDecimal threshold) {
        ProductVariant v = EntityLookup.require(variants, variantId, "Variant");
        v.setReorderThreshold(threshold);
        return toVariantDtos(List.of(v)).get(0);
    }

    @Transactional
    public VariantDto setVariantActive(UUID variantId, boolean active) {
        ProductVariant v = EntityLookup.require(variants, variantId, "Variant");
        v.setActive(active);
        return toVariantDtos(List.of(v)).get(0);
    }

    // ------------------------------------------------------------------ mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ch

    @Transactional
    public VariantDto addBarcode(UUID variantId, String code) {
        ProductVariant v = EntityLookup.require(variants, variantId, "Variant");
        attachBarcode(v.getId(), code);
        return toVariantDtos(List.of(v)).get(0);
    }

    /** Sinh mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ EAN-13 nÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢i bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ (tiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Ân tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ 29) chÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°a ai dÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng. */
    @Transactional
    public VariantDto generateBarcode(UUID variantId) {
        ProductVariant v = EntityLookup.require(variants, variantId, "Variant");
        for (int i = 0; i < 20; i++) {
            String code = Ean13.generateInternal();
            if (!barcodes.existsByCode(code)) {
                attachBarcode(v.getId(), code);
                return toVariantDtos(List.of(v)).get(0);
            }
        }
        throw BusinessException.conflict("Could not generate a unique barcode, please retry");
    }

    @Transactional
    public void deleteBarcode(UUID variantId, UUID barcodeId) {
        Barcode b = EntityLookup.require(barcodes, barcodeId, "Barcode");
        if (!b.getSkuId().equals(variantId)) throw BusinessException.notFound("Barcode not found for this variant");
        barcodes.delete(b);
    }

    // ------------------------------------------------------------------ nÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢i bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢

    private ProductVariant createVariant(UUID productId, VariantRequest r) {
        String sku = (r.skuCode() == null || r.skuCode().isBlank()) ? generateSkuCode() : r.skuCode().trim();
        if (variants.existsBySkuCodeIgnoreCase(sku)) throw BusinessException.conflict("SKU code already exists: " + sku);

        ProductVariant v = new ProductVariant();
        v.setProductId(productId);
        v.setSkuCode(sku);
        v.setColor(blankToNull(r.color()));
        v.setSize(blankToNull(r.size()));
        v.setRetailPrice(r.retailPrice());
        v.setWholesalePrice(r.wholesalePrice());
        if (r.reorderThreshold() != null) v.setReorderThreshold(r.reorderThreshold());
        v = variants.save(v);

        String code = blankToNull(r.barcode());
        if (code != null) attachBarcode(v.getId(), code);
        return v;
    }

    /** EAN-13 (13 sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“) phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£i ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âºng chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¯ sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ kiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢m tra; mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c (nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n xuÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¥t/nÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢i bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢) lÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°u dÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ng CODE128. */
    private void attachBarcode(UUID variantId, String raw) {
        String code = raw.trim();
        if (!code.matches("[\\x21-\\x7E]{1,50}"))
            throw BusinessException.badRequest("Barcode chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â° gÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œm kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â½ tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â± in ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c, khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ khoÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ng trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¯ng, tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“i ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“a 50 kÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â½ tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â±");
        BarcodeType type;
        if (code.matches("\\d{13}")) {
            if (!Ean13.isValid(code)) throw BusinessException.badRequest("EAN-13 sai chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¯ sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ kiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢m tra");
            type = BarcodeType.EAN13;
        } else {
            type = BarcodeType.CODE128;
        }
        if (barcodes.existsByCode(code)) throw BusinessException.conflict("Barcode already assigned: " + code);
        Barcode b = new Barcode();
        b.setSkuId(variantId);
        b.setCode(code);
        b.setType(type);
        barcodes.save(b);
    }

    private String generateSkuCode() {
        for (int i = 0; i < 20; i++) {
            String sku = "SKU-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
            if (!variants.existsBySkuCodeIgnoreCase(sku)) return sku;
        }
        throw BusinessException.conflict("Could not generate a unique SKU code, please retry");
    }

    private static void ensureNoDuplicatesInRequest(List<VariantRequest> list) {
        Set<String> skus = new HashSet<>();
        Set<String> codes = new HashSet<>();
        for (VariantRequest v : list) {
            String sku = blankToNull(v.skuCode());
            if (sku != null && !skus.add(sku.toLowerCase(Locale.ROOT)))
                throw BusinessException.badRequest("Duplicate SKU code in request: " + sku);
            String bc = blankToNull(v.barcode());
            if (bc != null && !codes.add(bc))
                throw BusinessException.badRequest("Duplicate barcode in request: " + bc);
        }
    }

    private static boolean hasAttribute(VariantRequest v) {
        return blankToNull(v.color()) != null || blankToNull(v.size()) != null;
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    // ------------------------------------------------------------------ map sang DTO (gom truy vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¥n, trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh N+1)

    private List<ProductDto> toProductDtos(List<Product> ps) {
        if (ps.isEmpty()) return List.of();
        List<UUID> ids = ps.stream().map(Product::getId).toList();
        List<ProductVariant> vs = variants.findByProductIdIn(ids);
        Map<UUID, String> names = ps.stream().collect(Collectors.toMap(Product::getId, Product::getName));
        Map<UUID, List<VariantDto>> byProduct = toVariantDtos(vs, names).stream()
                .collect(Collectors.groupingBy(VariantDto::productId));
        return ps.stream().map(p -> new ProductDto(p.getId(), p.getCategoryId(), p.getBrandId(), p.getName(),
                p.getDescription(), p.isHasVariants(), p.isActive(),
                byProduct.getOrDefault(p.getId(), List.of()))).toList();
    }

    private List<VariantDto> toVariantDtos(List<ProductVariant> vs) {
        if (vs.isEmpty()) return List.of();
        Set<UUID> productIds = vs.stream().map(ProductVariant::getProductId).collect(Collectors.toSet());
        Map<UUID, String> names = products.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));
        return toVariantDtos(vs, names);
    }

    private List<VariantDto> toVariantDtos(List<ProductVariant> vs, Map<UUID, String> productNames) {
        if (vs.isEmpty()) return List.of();
        Map<UUID, List<BarcodeDto>> bcs = barcodes.findBySkuIdIn(vs.stream().map(ProductVariant::getId).toList()).stream()
                .collect(Collectors.groupingBy(Barcode::getSkuId,
                        Collectors.mapping(b -> new BarcodeDto(b.getId(), b.getCode(), b.getType()), Collectors.toList())));
        return vs.stream()
                .sorted(Comparator.comparing(ProductVariant::getSkuCode))
                .map(v -> new VariantDto(v.getId(), v.getProductId(), productNames.get(v.getProductId()), v.getSkuCode(),
                        v.getColor(), v.getSize(), v.getRetailPrice(), v.getWholesalePrice(), v.getCurrentAverageCost(),
                        v.getReorderThreshold(), v.isActive(), bcs.getOrDefault(v.getId(), List.of())))
                .toList();
    }
}
