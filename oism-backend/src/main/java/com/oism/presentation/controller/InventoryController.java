package com.oism.presentation.controller;

import com.oism.application.service.UnifiedInventoryService;
import com.oism.infrastructure.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final UnifiedInventoryService inventory;

    public InventoryController(UnifiedInventoryService inventory) {
        this.inventory = inventory;
    }

    // ---- Phiếu nhập kho ----
    @PostMapping("/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> createReceipt(@AuthenticationPrincipal CurrentUser user,
                                             @RequestBody Map<String, Object> req) {
        return inventory.createReceipt(user, req);
    }

    @GetMapping("/receipts")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public List listReceipts(@AuthenticationPrincipal CurrentUser user) {
        return inventory.listReceipts(user);
    }

    @GetMapping("/receipts/{id}")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> getReceipt(@AuthenticationPrincipal CurrentUser user,
                                          @PathVariable UUID id) {
        return inventory.getReceipt(user, id);
    }

    @PostMapping("/receipts/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> confirmReceipt(@AuthenticationPrincipal CurrentUser user,
                                              @PathVariable UUID id) {
        return inventory.confirmReceipt(user, id);
    }

    @PostMapping("/receipts/{id}/cancel")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> cancelReceipt(@AuthenticationPrincipal CurrentUser user,
                                             @PathVariable UUID id) {
        return inventory.cancelReceipt(user, id);
    }

    // ---- Điều chuyển kho nội bộ ----
    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> createTransfer(@AuthenticationPrincipal CurrentUser user,
                                              @RequestBody Map<String, Object> req) {
        return inventory.createTransfer(user, req);
    }

    @GetMapping("/transfers")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public List listTransfers(@AuthenticationPrincipal CurrentUser user) {
        return inventory.listTransfers(user);
    }

    @GetMapping("/transfers/{id}")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> getTransfer(@AuthenticationPrincipal CurrentUser user,
                                           @PathVariable UUID id) {
        return inventory.getTransfer(user, id);
    }

    @PostMapping({"/transfers/{id}/dispatch", "/transfers/{id}/ship"})
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> dispatch(@AuthenticationPrincipal CurrentUser user,
                                        @PathVariable UUID id) {
        return inventory.dispatchTransfer(user, id);
    }

    @PostMapping("/transfers/{id}/receive")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> receive(@AuthenticationPrincipal CurrentUser user,
                                       @PathVariable UUID id) {
        return inventory.receiveTransfer(user, id);
    }

    @PostMapping("/transfers/{id}/cancel")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> cancelTransfer(@AuthenticationPrincipal CurrentUser user,
                                              @PathVariable UUID id) {
        return inventory.cancelTransfer(user, id);
    }

    // ---- Kiểm kê kho ----
    @PostMapping("/stocktakes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> createStocktake(@AuthenticationPrincipal CurrentUser user,
                                               @RequestBody Map<String, Object> req) {
        return inventory.createStocktake(user, req);
    }

    @GetMapping("/stocktakes")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public List listStocktakes(@AuthenticationPrincipal CurrentUser user) {
        return inventory.listStocktakes(user);
    }

    @GetMapping("/stocktakes/{id}")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> getStocktake(@AuthenticationPrincipal CurrentUser user,
                                            @PathVariable UUID id) {
        return inventory.getStocktake(user, id);
    }

    @PutMapping("/stocktakes/{id}/counts")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> saveCounts(@AuthenticationPrincipal CurrentUser user,
                                          @PathVariable UUID id,
                                          @RequestBody Object counts) {
        return inventory.saveStocktakeCounts(user, id, counts);
    }

    @PostMapping("/stocktakes/{id}/complete")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> completeStocktake(@AuthenticationPrincipal CurrentUser user,
                                                 @PathVariable UUID id) {
        return inventory.completeStocktake(user, id);
    }

    @DeleteMapping("/stocktakes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public void deleteStocktake(@AuthenticationPrincipal CurrentUser user,
                                @PathVariable UUID id) {
        inventory.deleteStocktake(user, id);
    }

    // ---- Sổ cái & Tồn kho ----
    @GetMapping("/ledger")
    @PreAuthorize("hasAnyRole('OWNER','STAFF')")
    public Map<String, Object> ledger(@AuthenticationPrincipal CurrentUser user,
                                      @RequestParam(required = false) UUID branchId,
                                      @RequestParam(required = false) UUID skuId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "50") int size) {
        return inventory.searchLedger(user, branchId, skuId, page, size);
    }

    @GetMapping("/stock")
    @PreAuthorize("hasAnyRole('OWNER','STAFF','CASHIER')")
    public List stock(@AuthenticationPrincipal CurrentUser user,
                                           @RequestParam(required = false) UUID branchId) {
        return inventory.getStock(user, branchId);
    }
}