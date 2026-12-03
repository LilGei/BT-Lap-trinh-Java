package com.oism.presentation.controller;

import com.oism.application.dto.AuthUser.*;
import com.oism.application.dto.CatalogDtos.*;

import com.oism.application.service.ProductService;
import com.oism.domain.model.Barcode;

import com.oism.application.dto.PageDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * ÃƒÆ’Ã¢â‚¬Å¾Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âc: mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Âi vai trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â² (Cashier cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§n tÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬m hÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â ng ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¸ POS).
 * Ghi sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â©m/SKU/barcode/ngÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¡ng tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œn: Owner + Staff. GiÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ niÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âªm yÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¿t: chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â° Owner (theo sÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â¡ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œ use case).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {
    private static final String WRITE = "hasAnyRole('OWNER','STAFF')";
    private static final String OWNER = "hasRole('OWNER')";
    private final ProductService service;

    @GetMapping("/products")
    public PageDto<ProductDto> list(@RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return service.list(q, page, size);
    }

    @GetMapping("/products/{id}")
    public ProductDto get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping("/products")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto create(@Valid @RequestBody ProductRequest r) { return service.create(r); }

    @PutMapping("/products/{id}")
    @PreAuthorize(WRITE)
    public ProductDto update(@PathVariable UUID id, @Valid @RequestBody ProductUpdateRequest r) {
        return service.update(id, r);
    }

    @PatchMapping("/products/{id}/active")
    @PreAuthorize(WRITE)
    public ProductDto setActive(@PathVariable UUID id, @RequestParam boolean value) {
        return service.setActive(id, value);
    }

    @PostMapping("/products/{id}/variants")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto addVariant(@PathVariable UUID id, @Valid @RequestBody VariantRequest r) {
        return service.addVariant(id, r);
    }

    @GetMapping("/variants/search")
    public PageDto<VariantDto> search(@RequestParam(defaultValue = "") String q,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.search(q, page, size);
    }

    @GetMapping("/variants/by-barcode/{code}")
    public VariantDto byBarcode(@PathVariable String code) { return service.findByBarcode(code); }

    @PutMapping("/variants/{id}/prices")
    @PreAuthorize(OWNER)
    public VariantDto updatePrices(@PathVariable UUID id, @Valid @RequestBody PriceRequest r) {
        return service.updatePrices(id, r);
    }

    @PutMapping("/variants/{id}/reorder-threshold")
    @PreAuthorize(WRITE)
    public VariantDto updateThreshold(@PathVariable UUID id, @Valid @RequestBody ThresholdRequest r) {
        return service.updateReorderThreshold(id, r.reorderThreshold());
    }

    @PatchMapping("/variants/{id}/active")
    @PreAuthorize(WRITE)
    public VariantDto setVariantActive(@PathVariable UUID id, @RequestParam boolean value) {
        return service.setVariantActive(id, value);
    }

    @PostMapping("/variants/{id}/barcodes")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public VariantDto addBarcode(@PathVariable UUID id, @Valid @RequestBody BarcodeRequest r) {
        return service.addBarcode(id, r.code());
    }

    @PostMapping("/variants/{id}/barcodes/generate")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public VariantDto generateBarcode(@PathVariable UUID id) { return service.generateBarcode(id); }

    @DeleteMapping("/variants/{id}/barcodes/{barcodeId}")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBarcode(@PathVariable UUID id, @PathVariable UUID barcodeId) {
        service.deleteBarcode(id, barcodeId);
    }
}
