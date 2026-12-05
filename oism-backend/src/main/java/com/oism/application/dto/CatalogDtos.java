package com.oism.application.dto;

import com.oism.application.dto.AuthUser.*;
import com.oism.application.dto.CatalogDtos.*;

import com.oism.domain.enums.BarcodeType;
import com.oism.domain.model.Barcode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** DTO cho FR-PROD: thÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â¡ng hiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¡u, danh mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¥c, sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â©m, biÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿n thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ SKU, mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡ch, giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡. */
public final class CatalogDtos {
    private CatalogDtos() {}

    public record BrandRequest(@NotBlank @Size(max = 200) String name) {}
    public record BrandDto(UUID id, String name) {}

    public record CategoryRequest(@NotBlank @Size(max = 200) String name, UUID parentId) {}
    public record CategoryDto(UUID id, UUID parentId, String name) {}

    /** skuCode ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ng -> hÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¡ thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ng tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â± sinh. barcode ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ng -> chÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°a gÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n (cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€ Ã¢â‚¬â„¢ sinh sau). */
    public record VariantRequest(
            @Size(max = 64) String skuCode,
            @Size(max = 50) String color,
            @Size(max = 50) String size,
            @NotNull @PositiveOrZero BigDecimal retailPrice,
            @NotNull @PositiveOrZero BigDecimal wholesalePrice,
            @PositiveOrZero BigDecimal reorderThreshold,
            @Size(max = 50) String barcode) {}

    public record ProductRequest(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 2000) String description,
            @NotNull UUID categoryId,
            UUID brandId,
            @NotEmpty @Valid List<VariantRequest> variants) {}

    public record ProductUpdateRequest(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 2000) String description,
            @NotNull UUID categoryId,
            UUID brandId) {}

    public record PriceRequest(@NotNull @PositiveOrZero BigDecimal retailPrice,
                               @NotNull @PositiveOrZero BigDecimal wholesalePrice) {}

    public record ThresholdRequest(@NotNull @PositiveOrZero BigDecimal reorderThreshold) {}

    public record BarcodeRequest(@NotBlank @Size(max = 50) String code) {}

    public record BarcodeDto(UUID id, String code, BarcodeType type) {}

    /** averageCost = giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“n bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬nh quÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢n hiÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¡n tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡i (FR-COST-01), khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi giÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n. */
    public record VariantDto(UUID id, UUID productId, String productName, String skuCode, String color, String size,
                             BigDecimal retailPrice, BigDecimal wholesalePrice, BigDecimal averageCost,
                             BigDecimal reorderThreshold, boolean active, List<BarcodeDto> barcodes) {}

    public record ProductDto(UUID id, UUID categoryId, UUID brandId, String name, String description,
                             boolean hasVariants, boolean active, List<VariantDto> variants) {}
}
