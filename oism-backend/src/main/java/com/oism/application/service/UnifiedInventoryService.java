package com.oism.application.service;

import com.oism.domain.exception.BusinessException;
import com.oism.infrastructure.security.CurrentUser;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UnifiedInventoryService {
    private final NamedParameterJdbcTemplate jdbc;

    public UnifiedInventoryService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ==================== 1. PHIẾU NHẬP KHO & GIÁ VỐN BÌNH QUÂN ====================

    @Transactional
    public Map<String, Object> createReceipt(CurrentUser user, Map<String, Object> body) {
        UUID branchId = parseUuid(body.get("branchId"), "branchId");
        assertBranch(user.tenantId(), branchId);
        List<Map<String, Object>> rawItems = asListOfMaps(body.get("items"));
        if (rawItems.isEmpty()) throw BusinessException.badRequest("Phiếu nhập phải có ít nhất 1 sản phẩm");

        String code = str(body.get("code"));
        if (code == null || code.isBlank()) code = "PN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String supplierName = str(body.get("supplierName"));
        if (supplierName == null || supplierName.isBlank()) supplierName = "Nhà cung cấp mặc định";
        String note = str(body.get("note"));

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<Map<String, Object>> parsedItems = new ArrayList<>();
        for (Map<String, Object> item : rawItems) {
            UUID skuId = parseUuid(item.get("skuId"), "skuId");
            assertSku(user.tenantId(), skuId);
            int qty = parseInt(item.get("quantity"), "quantity");
            if (qty <= 0) throw BusinessException.badRequest("Số lượng nhập phải lớn hơn 0");
            Object rawPrice = item.get("importPrice") != null ? item.get("importPrice") : item.get("unitPrice");
            BigDecimal price = parseDecimal(rawPrice, "importPrice");
            if (price.signum() < 0) throw BusinessException.badRequest("Đơn giá nhập không hợp lệ");
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(qty)));
            parsedItems.add(Map.of("skuId", skuId, "quantity", qty, "importPrice", price));
        }

        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO inv_receipts (id, tenant_id, branch_id, code, supplier_name, note, status, total_amount, created_by)
                VALUES (:id, :tenant, :branch, :code, :supplier, :note, 'DRAFT', :total, :user)
                """, new MapSqlParameterSource().addValue("id", id).addValue("tenant", user.tenantId())
                .addValue("branch", branchId).addValue("code", code).addValue("supplier", supplierName)
                .addValue("note", note).addValue("total", totalAmount.setScale(2, RoundingMode.HALF_UP))
                .addValue("user", user.userId()));

        for (Map<String, Object> item : parsedItems) {
            jdbc.update("""
                    INSERT INTO inv_receipt_items (receipt_id, sku_id, quantity, import_price)
                    VALUES (:receiptId, :skuId, :qty, :price)
                    """, Map.of("receiptId", id, "skuId", item.get("skuId"),
                    "qty", item.get("quantity"), "price", item.get("importPrice")));
        }
        return getReceipt(user, id);
    }

    @Transactional
    public Map<String, Object> confirmReceipt(CurrentUser user, UUID id) {
        Map<String, Object> receipt = lockDoc("inv_receipts", user.tenantId(), id, "Phiếu nhập");
        if (!"DRAFT".equals(receipt.get("status")))
            throw BusinessException.conflict("Chỉ có thể xác nhận phiếu nhập ở trạng thái DRAFT");

        UUID branchId = (UUID) receipt.get("branchId");
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT sku_id AS "skuId", quantity, import_price AS "importPrice"
                FROM inv_receipt_items WHERE receipt_id = :id ORDER BY sku_id
                """, Map.of("id", id));

        for (Map<String, Object> item : items) {
            UUID skuId = (UUID) item.get("skuId");
            int qty = ((Number) item.get("quantity")).intValue();
            BigDecimal importPrice = (BigDecimal) item.get("importPrice");

            BigDecimal oldAvg = jdbc.queryForObject("""
                    SELECT current_average_cost FROM product_variants
                    WHERE tenant_id = :tenant AND id = :sku FOR UPDATE
                    """, Map.of("tenant", user.tenantId(), "sku", skuId), BigDecimal.class);
            if (oldAvg == null) oldAvg = BigDecimal.ZERO;

            Integer oldStock = jdbc.queryForObject("""
                    SELECT COALESCE(SUM(on_hand), 0) FROM stock_balances
                    WHERE tenant_id = :tenant AND sku_id = :sku
                    """, Map.of("tenant", user.tenantId(), "sku", skuId), Integer.class);
            if (oldStock == null) oldStock = 0;

            int newTotalStock = oldStock + qty;
            BigDecimal newAvg = newTotalStock > 0
                    ? oldAvg.multiply(BigDecimal.valueOf(oldStock))
                            .add(importPrice.multiply(BigDecimal.valueOf(qty)))
                            .divide(BigDecimal.valueOf(newTotalStock), 4, RoundingMode.HALF_UP)
                    : importPrice.setScale(4, RoundingMode.HALF_UP);

            jdbc.update("""
                    UPDATE product_variants SET current_average_cost = :avg
                    WHERE tenant_id = :tenant AND id = :sku
                    """, Map.of("avg", newAvg, "tenant", user.tenantId(), "sku", skuId));

            int balanceAfter = adjustStock(user.tenantId(), branchId, skuId, qty, false);
            insertLedger(user.tenantId(), branchId, skuId, "IN", "PURCHASE", qty, balanceAfter,
                    importPrice, "PURCHASE_RECEIPT", id, (String) receipt.get("note"), user.userId());
        }

        jdbc.update("""
                UPDATE inv_receipts SET status = 'CONFIRMED', confirmed_at = now()
                WHERE tenant_id = :tenant AND id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        return getReceipt(user, id);
    }

    @Transactional
    public Map<String, Object> cancelReceipt(CurrentUser user, UUID id) {
        Map<String, Object> receipt = lockDoc("inv_receipts", user.tenantId(), id, "Phiếu nhập");
        if (!"DRAFT".equals(receipt.get("status")))
            throw BusinessException.conflict("Chỉ có thể hủy phiếu nhập ở trạng thái DRAFT");
        jdbc.update("UPDATE inv_receipts SET status = 'CANCELLED' WHERE tenant_id = :tenant AND id = :id",
                Map.of("tenant", user.tenantId(), "id", id));
        return getReceipt(user, id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReceipts(CurrentUser user) {
        return jdbc.queryForList("""
                SELECT r.id, r.code, r.branch_id AS "branchId", b.name AS "branchName",
                       r.supplier_name AS "supplierName", r.note, r.status,
                       r.total_amount AS "totalAmount", r.created_at AS "createdAt",
                       r.confirmed_at AS "confirmedAt"
                FROM inv_receipts r
                LEFT JOIN branches b ON b.id = r.branch_id
                WHERE r.tenant_id = :tenant
                ORDER BY r.created_at DESC
                """, Map.of("tenant", user.tenantId()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getReceipt(CurrentUser user, UUID id) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT r.id, r.code, r.branch_id AS "branchId", b.name AS "branchName",
                       r.supplier_name AS "supplierName", r.note, r.status,
                       r.total_amount AS "totalAmount", r.created_at AS "createdAt",
                       r.confirmed_at AS "confirmedAt"
                FROM inv_receipts r
                LEFT JOIN branches b ON b.id = r.branch_id
                WHERE r.tenant_id = :tenant AND r.id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        if (rows.isEmpty()) throw BusinessException.notFound("Không tìm thấy phiếu nhập");
        Map<String, Object> doc = new LinkedHashMap<>(rows.getFirst());
        doc.put("items", jdbc.queryForList("""
                SELECT i.id, i.sku_id AS "skuId", v.sku_code AS "skuCode", p.name AS "productName",
                       i.quantity, i.import_price AS "importPrice", i.import_price AS "unitPrice"
                FROM inv_receipt_items i
                JOIN product_variants v ON v.id = i.sku_id
                JOIN products p ON p.id = v.product_id
                WHERE i.receipt_id = :id ORDER BY v.sku_code
                """, Map.of("id", id)));
        return doc;
    }

    // ==================== 2. ĐIỀU CHUYỂN KHO NỘI BỘ ====================

    @Transactional
    public Map<String, Object> createTransfer(CurrentUser user, Map<String, Object> body) {
        UUID fromBranchId = parseUuid(body.get("fromBranchId"), "fromBranchId");
        UUID toBranchId = parseUuid(body.get("toBranchId"), "toBranchId");
        if (fromBranchId.equals(toBranchId))
            throw BusinessException.badRequest("Kho xuất và kho nhận phải khác nhau");
        assertBranch(user.tenantId(), fromBranchId);
        assertBranch(user.tenantId(), toBranchId);

        List<Map<String, Object>> rawItems = asListOfMaps(body.get("items"));
        if (rawItems.isEmpty()) throw BusinessException.badRequest("Phiếu điều chuyển chưa có sản phẩm");

        String code = str(body.get("code"));
        if (code == null || code.isBlank()) code = "DC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String note = str(body.get("note"));

        List<Map<String, Object>> parsedItems = new ArrayList<>();
        for (Map<String, Object> item : rawItems) {
            UUID skuId = parseUuid(item.get("skuId"), "skuId");
            assertSku(user.tenantId(), skuId);
            int qty = parseInt(item.get("quantity"), "quantity");
            if (qty <= 0) throw BusinessException.badRequest("Số lượng điều chuyển phải lớn hơn 0");
            parsedItems.add(Map.of("skuId", skuId, "quantity", qty));
        }

        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO inv_transfers (id, tenant_id, from_branch_id, to_branch_id, code, note, status, created_by)
                VALUES (:id, :tenant, :fromBranch, :toBranch, :code, :note, 'DRAFT', :user)
                """, new MapSqlParameterSource().addValue("id", id).addValue("tenant", user.tenantId())
                .addValue("fromBranch", fromBranchId).addValue("toBranch", toBranchId)
                .addValue("code", code).addValue("note", note).addValue("user", user.userId()));

        for (Map<String, Object> item : parsedItems) {
            jdbc.update("""
                    INSERT INTO inv_transfer_items (transfer_id, sku_id, quantity)
                    VALUES (:transferId, :skuId, :qty)
                    """, Map.of("transferId", id, "skuId", item.get("skuId"), "qty", item.get("quantity")));
        }
        return getTransfer(user, id);
    }

    @Transactional
    public Map<String, Object> dispatchTransfer(CurrentUser user, UUID id) {
        Map<String, Object> tr = lockDoc("inv_transfers", user.tenantId(), id, "Phiếu điều chuyển");
        if (!"DRAFT".equals(tr.get("status")))
            throw BusinessException.conflict("Chỉ có thể xuất chuyển phiếu ở trạng thái DRAFT");
        UUID fromBranch = (UUID) tr.get("fromBranchId");
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT sku_id AS "skuId", quantity FROM inv_transfer_items WHERE transfer_id = :id ORDER BY sku_id
                """, Map.of("id", id));

        for (Map<String, Object> item : items) {
            UUID skuId = (UUID) item.get("skuId");
            int qty = ((Number) item.get("quantity")).intValue();
            BigDecimal avgCost = getAverageCost(user.tenantId(), skuId);
            int balanceAfter = adjustStock(user.tenantId(), fromBranch, skuId, -qty, false);
            insertLedger(user.tenantId(), fromBranch, skuId, "OUT", "TRANSFER_OUT", qty, balanceAfter,
                    avgCost, "STOCK_TRANSFER", id, (String) tr.get("note"), user.userId());
        }
        jdbc.update("""
                UPDATE inv_transfers SET status = 'IN_TRANSIT', dispatched_at = now()
                WHERE tenant_id = :tenant AND id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        return getTransfer(user, id);
    }

    @Transactional
    public Map<String, Object> receiveTransfer(CurrentUser user, UUID id) {
        Map<String, Object> tr = lockDoc("inv_transfers", user.tenantId(), id, "Phiếu điều chuyển");
        if (!"IN_TRANSIT".equals(tr.get("status")))
            throw BusinessException.conflict("Chỉ có thể nhận hàng khi phiếu đang ở trạng thái IN_TRANSIT");
        UUID toBranch = (UUID) tr.get("toBranchId");
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT sku_id AS "skuId", quantity FROM inv_transfer_items WHERE transfer_id = :id ORDER BY sku_id
                """, Map.of("id", id));

        for (Map<String, Object> item : items) {
            UUID skuId = (UUID) item.get("skuId");
            int qty = ((Number) item.get("quantity")).intValue();
            BigDecimal avgCost = getAverageCost(user.tenantId(), skuId);
            int balanceAfter = adjustStock(user.tenantId(), toBranch, skuId, qty, false);
            insertLedger(user.tenantId(), toBranch, skuId, "IN", "TRANSFER_IN", qty, balanceAfter,
                    avgCost, "STOCK_TRANSFER", id, (String) tr.get("note"), user.userId());
        }
        jdbc.update("""
                UPDATE inv_transfers SET status = 'RECEIVED', received_at = now()
                WHERE tenant_id = :tenant AND id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        return getTransfer(user, id);
    }

    @Transactional
    public Map<String, Object> cancelTransfer(CurrentUser user, UUID id) {
        Map<String, Object> tr = lockDoc("inv_transfers", user.tenantId(), id, "Phiếu điều chuyển");
        String status = (String) tr.get("status");
        if ("IN_TRANSIT".equals(status)) {
            UUID fromBranch = (UUID) tr.get("fromBranchId");
            List<Map<String, Object>> items = jdbc.queryForList("""
                    SELECT sku_id AS "skuId", quantity FROM inv_transfer_items WHERE transfer_id = :id ORDER BY sku_id
                    """, Map.of("id", id));
            for (Map<String, Object> item : items) {
                UUID skuId = (UUID) item.get("skuId");
                int qty = ((Number) item.get("quantity")).intValue();
                BigDecimal avgCost = getAverageCost(user.tenantId(), skuId);
                int balanceAfter = adjustStock(user.tenantId(), fromBranch, skuId, qty, false);
                insertLedger(user.tenantId(), fromBranch, skuId, "IN", "TRANSFER_RETURN", qty, balanceAfter,
                        avgCost, "STOCK_TRANSFER", id, "Hoàn kho hủy điều chuyển", user.userId());
            }
        } else if (!"DRAFT".equals(status)) {
            throw BusinessException.conflict("Không thể hủy phiếu điều chuyển ở trạng thái " + status);
        }
        jdbc.update("UPDATE inv_transfers SET status = 'CANCELLED' WHERE tenant_id = :tenant AND id = :id",
                Map.of("tenant", user.tenantId(), "id", id));
        return getTransfer(user, id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listTransfers(CurrentUser user) {
        return jdbc.queryForList("""
                SELECT t.id, t.code, t.from_branch_id AS "fromBranchId", fb.name AS "fromBranchName",
                       t.to_branch_id AS "toBranchId", tb.name AS "toBranchName",
                       t.note, t.status, t.created_at AS "createdAt",
                       t.dispatched_at AS "dispatchedAt", t.received_at AS "receivedAt"
                FROM inv_transfers t
                LEFT JOIN branches fb ON fb.id = t.from_branch_id
                LEFT JOIN branches tb ON tb.id = t.to_branch_id
                WHERE t.tenant_id = :tenant
                ORDER BY t.created_at DESC
                """, Map.of("tenant", user.tenantId()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getTransfer(CurrentUser user, UUID id) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT t.id, t.code, t.from_branch_id AS "fromBranchId", fb.name AS "fromBranchName",
                       t.to_branch_id AS "toBranchId", tb.name AS "toBranchName",
                       t.note, t.status, t.created_at AS "createdAt",
                       t.dispatched_at AS "dispatchedAt", t.received_at AS "receivedAt"
                FROM inv_transfers t
                LEFT JOIN branches fb ON fb.id = t.from_branch_id
                LEFT JOIN branches tb ON tb.id = t.to_branch_id
                WHERE t.tenant_id = :tenant AND t.id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        if (rows.isEmpty()) throw BusinessException.notFound("Không tìm thấy phiếu điều chuyển");
        Map<String, Object> doc = new LinkedHashMap<>(rows.getFirst());
        doc.put("items", jdbc.queryForList("""
                SELECT i.id, i.sku_id AS "skuId", v.sku_code AS "skuCode", p.name AS "productName", i.quantity
                FROM inv_transfer_items i
                JOIN product_variants v ON v.id = i.sku_id
                JOIN products p ON p.id = v.product_id
                WHERE i.transfer_id = :id ORDER BY v.sku_code
                """, Map.of("id", id)));
        return doc;
    }

    // ==================== 3. KIỂM KÊ KHO THỰC TẾ ====================

    @Transactional
    public Map<String, Object> createStocktake(CurrentUser user, Map<String, Object> body) {
        UUID branchId = parseUuid(body.get("branchId"), "branchId");
        assertBranch(user.tenantId(), branchId);
        String code = str(body.get("code"));
        if (code == null || code.isBlank()) code = "KK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String note = str(body.get("note"));

        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO inv_stocktakes (id, tenant_id, branch_id, code, note, status, created_by)
                VALUES (:id, :tenant, :branch, :code, :note, 'IN_PROGRESS', :user)
                """, new MapSqlParameterSource().addValue("id", id).addValue("tenant", user.tenantId())
                .addValue("branch", branchId).addValue("code", code).addValue("note", note)
                .addValue("user", user.userId()));

        List<Map<String, Object>> initialItems = asListOfMaps(body.get("items") != null ? body.get("items") : body.get("counts"));
        if (!initialItems.isEmpty()) {
            saveCountsInternal(user.tenantId(), id, initialItems);
        }
        return getStocktake(user, id);
    }

    @Transactional
    public Map<String, Object> saveStocktakeCounts(CurrentUser user, UUID id, Object body) {
        Map<String, Object> st = lockDoc("inv_stocktakes", user.tenantId(), id, "Phiếu kiểm kê");
        String status = (String) st.get("status");
        if (!"IN_PROGRESS".equals(status) && !"OPEN".equals(status))
            throw BusinessException.conflict("Phiếu kiểm kê đã đóng, không thể cập nhật số đếm");

        List<Map<String, Object>> rawItems;
        if (body instanceof Map<?, ?> m) {
            rawItems = asListOfMaps(m.get("items") != null ? m.get("items") : m.get("counts"));
        } else {
            rawItems = asListOfMaps(body);
        }
        saveCountsInternal(user.tenantId(), id, rawItems);
        return getStocktake(user, id);
    }

    private void saveCountsInternal(UUID tenantId, UUID stocktakeId, List<Map<String, Object>> rawItems) {
        for (Map<String, Object> item : rawItems) {
            UUID skuId = parseUuid(item.get("skuId"), "skuId");
            assertSku(tenantId, skuId);
            Object rawQty = item.get("countedQty") != null ? item.get("countedQty") : item.get("actualQuantity");
            int countedQty = parseInt(rawQty, "countedQty");
            if (countedQty < 0) throw BusinessException.badRequest("Số đếm thực tế không được âm");

            int updated = jdbc.update("""
                    UPDATE inv_stocktake_items SET counted_qty = :qty
                    WHERE stocktake_id = :stId AND sku_id = :skuId
                    """, Map.of("qty", countedQty, "stId", stocktakeId, "skuId", skuId));
            if (updated == 0) {
                jdbc.update("""
                        INSERT INTO inv_stocktake_items (stocktake_id, sku_id, counted_qty)
                        VALUES (:stId, :skuId, :qty)
                        """, Map.of("stId", stocktakeId, "skuId", skuId, "qty", countedQty));
            }
        }
    }

    @Transactional
    public Map<String, Object> completeStocktake(CurrentUser user, UUID id) {
        Map<String, Object> st = lockDoc("inv_stocktakes", user.tenantId(), id, "Phiếu kiểm kê");
        String status = (String) st.get("status");
        if (!"IN_PROGRESS".equals(status) && !"OPEN".equals(status))
            throw BusinessException.conflict("Phiếu kiểm kê đã hoàn tất trước đó");

        UUID branchId = (UUID) st.get("branchId");
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT id, sku_id AS "skuId", counted_qty AS "countedQty"
                FROM inv_stocktake_items WHERE stocktake_id = :id ORDER BY sku_id
                """, Map.of("id", id));

        for (Map<String, Object> item : items) {
            UUID skuId = (UUID) item.get("skuId");
            int countedQty = ((Number) item.get("countedQty")).intValue();
            int systemQty = getOnHandLocked(user.tenantId(), branchId, skuId);
            int diff = countedQty - systemQty;

            jdbc.update("""
                    UPDATE inv_stocktake_items SET system_qty = :sys, diff = :diff WHERE id = :itemId
                    """, Map.of("sys", systemQty, "diff", diff, "itemId", item.get("id")));

            if (diff != 0) {
                BigDecimal avgCost = getAverageCost(user.tenantId(), skuId);
                int balanceAfter = adjustStock(user.tenantId(), branchId, skuId, diff, true);
                insertLedger(user.tenantId(), branchId, skuId, diff > 0 ? "IN" : "OUT", "STOCKTAKE_ADJUST",
                        Math.abs(diff), balanceAfter, avgCost, "STOCKTAKE", id,
                        (String) st.get("note"), user.userId());
            }
        }

        jdbc.update("""
                UPDATE inv_stocktakes SET status = 'COMPLETED', completed_at = now()
                WHERE tenant_id = :tenant AND id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        return getStocktake(user, id);
    }

    @Transactional
    public void deleteStocktake(CurrentUser user, UUID id) {
        Map<String, Object> st = lockDoc("inv_stocktakes", user.tenantId(), id, "Phiếu kiểm kê");
        String status = (String) st.get("status");
        if (!"IN_PROGRESS".equals(status) && !"OPEN".equals(status))
            throw BusinessException.conflict("Chỉ có thể xóa phiên kiểm kê đang thực hiện");
        jdbc.update("DELETE FROM inv_stocktakes WHERE tenant_id = :tenant AND id = :id",
                Map.of("tenant", user.tenantId(), "id", id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStocktakes(CurrentUser user) {
        return jdbc.queryForList("""
                SELECT s.id, s.code, s.branch_id AS "branchId", b.name AS "branchName",
                       s.note, s.status, s.created_at AS "createdAt", s.completed_at AS "completedAt"
                FROM inv_stocktakes s
                LEFT JOIN branches b ON b.id = s.branch_id
                WHERE s.tenant_id = :tenant
                ORDER BY s.created_at DESC
                """, Map.of("tenant", user.tenantId()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStocktake(CurrentUser user, UUID id) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT s.id, s.code, s.branch_id AS "branchId", b.name AS "branchName",
                       s.note, s.status, s.created_at AS "createdAt", s.completed_at AS "completedAt"
                FROM inv_stocktakes s
                LEFT JOIN branches b ON b.id = s.branch_id
                WHERE s.tenant_id = :tenant AND s.id = :id
                """, Map.of("tenant", user.tenantId(), "id", id));
        if (rows.isEmpty()) throw BusinessException.notFound("Không tìm thấy phiếu kiểm kê");
        Map<String, Object> doc = new LinkedHashMap<>(rows.getFirst());
        doc.put("items", jdbc.queryForList("""
                SELECT i.id, i.sku_id AS "skuId", v.sku_code AS "skuCode", p.name AS "productName",
                       i.counted_qty AS "countedQty", i.counted_qty AS "actualQuantity",
                       i.system_qty AS "systemQty", i.diff
                FROM inv_stocktake_items i
                JOIN product_variants v ON v.id = i.sku_id
                JOIN products p ON p.id = v.product_id
                WHERE i.stocktake_id = :id ORDER BY v.sku_code
                """, Map.of("id", id)));
        return doc;
    }

    // ==================== 4. TỒN KHO & SỔ CÁI BẤT BIẾN ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getStock(CurrentUser user, UUID branchId) {
        MapSqlParameterSource p = new MapSqlParameterSource("tenant", user.tenantId());
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.branch_id AS "branchId", b.name AS "branchName",
                       s.sku_id AS "skuId", v.sku_code AS "skuCode", p.name AS "productName",
                       v.retail_price AS "retailPrice", v.current_average_cost AS "averageCost",
                       v.reorder_threshold AS "reorderThreshold",
                       s.on_hand AS "onHand", s.reserved, (s.on_hand - s.reserved) AS available
                FROM stock_balances s
                JOIN branches b ON b.id = s.branch_id
                JOIN product_variants v ON v.id = s.sku_id
                JOIN products p ON p.id = v.product_id
                WHERE s.tenant_id = :tenant
                """);
        if (branchId != null) {
            sql.append(" AND s.branch_id = :branch");
            p.addValue("branch", branchId);
        }
        sql.append(" ORDER BY b.name, v.sku_code");
        return jdbc.queryForList(sql.toString(), p);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> searchLedger(CurrentUser user, UUID branchId, UUID skuId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 200));
        MapSqlParameterSource p = new MapSqlParameterSource("tenant", user.tenantId())
                .addValue("limit", safeSize).addValue("offset", safePage * safeSize);
        StringBuilder where = new StringBuilder(" WHERE t.tenant_id = :tenant");
        if (branchId != null) { where.append(" AND t.branch_id = :branch"); p.addValue("branch", branchId); }
        if (skuId != null) { where.append(" AND t.sku_id = :sku"); p.addValue("sku", skuId); }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM inventory_transactions t" + where, p, Long.class);
        long totalElements = total == null ? 0L : total;

        List<Map<String, Object>> content = jdbc.queryForList("""
                SELECT t.id, t.branch_id AS "branchId", b.name AS "branchName",
                       t.sku_id AS "skuId", v.sku_code AS "skuCode", p.name AS "productName",
                       t.type, COALESCE(t.reason, t.reference_type) AS reason,
                       COALESCE(t.reason, t.reference_type) AS "referenceType",
                       t.quantity,
                       CASE WHEN t.type = 'OUT' THEN -t.quantity ELSE t.quantity END AS "quantityChange",
                       t.balance_after AS "balanceAfter",
                       t.unit_cost AS "unitCost", t.note, t.created_at AS "createdAt"
                FROM inventory_transactions t
                LEFT JOIN branches b ON b.id = t.branch_id
                LEFT JOIN product_variants v ON v.id = t.sku_id
                LEFT JOIN products p ON p.id = v.product_id
                """ + where + " ORDER BY t.created_at DESC, t.id DESC LIMIT :limit OFFSET :offset", p);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", content);
        result.put("totalElements", totalElements);
        result.put("totalPages", (int) Math.ceil((double) totalElements / safeSize));
        result.put("number", safePage);
        result.put("size", safeSize);
        return result;
    }

    // ==================== HELPERS ====================

    private int getOnHandLocked(UUID tenantId, UUID branchId, UUID skuId) {
        jdbc.update("""
                INSERT INTO stock_balances (tenant_id, branch_id, sku_id, on_hand, reserved, reorder_point)
                VALUES (:tenant, :branch, :sku, 0, 0, 0)
                ON CONFLICT (tenant_id, branch_id, sku_id) DO NOTHING
                """, Map.of("tenant", tenantId, "branch", branchId, "sku", skuId));
        Integer onHand = jdbc.queryForObject("""
                SELECT on_hand FROM stock_balances
                WHERE tenant_id = :tenant AND branch_id = :branch AND sku_id = :sku FOR UPDATE
                """, Map.of("tenant", tenantId, "branch", branchId, "sku", skuId), Integer.class);
        return onHand == null ? 0 : onHand;
    }

    private int adjustStock(UUID tenantId, UUID branchId, UUID skuId, int delta, boolean allowBelowReserved) {
        jdbc.update("""
                INSERT INTO stock_balances (tenant_id, branch_id, sku_id, on_hand, reserved, reorder_point)
                VALUES (:tenant, :branch, :sku, 0, 0, 0)
                ON CONFLICT (tenant_id, branch_id, sku_id) DO NOTHING
                """, Map.of("tenant", tenantId, "branch", branchId, "sku", skuId));

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT id, on_hand, reserved FROM stock_balances
                WHERE tenant_id = :tenant AND branch_id = :branch AND sku_id = :sku FOR UPDATE
                """, Map.of("tenant", tenantId, "branch", branchId, "sku", skuId));

        int onHand = ((Number) row.get("on_hand")).intValue();
        int reserved = ((Number) row.get("reserved")).intValue();
        int newOnHand = onHand + delta;
        int floor = allowBelowReserved ? 0 : reserved;
        if (newOnHand < floor) {
            throw BusinessException.conflict("Tồn kho khả dụng không đủ (hiện có: " + (onHand - reserved) + ")");
        }
        jdbc.update("UPDATE stock_balances SET on_hand = :onHand, updated_at = now() WHERE id = :id",
                Map.of("onHand", newOnHand, "id", row.get("id")));
        return newOnHand;
    }

    private void insertLedger(UUID tenantId, UUID branchId, UUID skuId, String type, String reason,
                              int quantity, int balanceAfter, BigDecimal unitCost,
                              String refType, UUID refId, String note, UUID userId) {
        jdbc.update("""
                INSERT INTO inventory_transactions
                    (tenant_id, branch_id, sku_id, type, reason, quantity, balance_after, unit_cost, reference_type, reference_id, note, created_by)
                VALUES
                    (:tenant, :branch, :sku, :type, :reason, :qty, :balance, :cost, :refType, :refId, :note, :user)
                """, new MapSqlParameterSource()
                .addValue("tenant", tenantId).addValue("branch", branchId).addValue("sku", skuId)
                .addValue("type", type).addValue("reason", reason).addValue("qty", quantity)
                .addValue("balance", balanceAfter).addValue("cost", unitCost)
                .addValue("refType", refType).addValue("refId", refId)
                .addValue("note", note).addValue("user", userId));
    }

    private BigDecimal getAverageCost(UUID tenantId, UUID skuId) {
        BigDecimal cost = jdbc.queryForObject("""
                SELECT current_average_cost FROM product_variants WHERE tenant_id = :tenant AND id = :sku
                """, Map.of("tenant", tenantId, "sku", skuId), BigDecimal.class);
        return cost == null ? BigDecimal.ZERO : cost;
    }

    private Map<String, Object> lockDoc(String table, UUID tenantId, UUID id, String label) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM " + table + " WHERE tenant_id = :tenant AND id = :id FOR UPDATE",
                Map.of("tenant", tenantId, "id", id));
        if (rows.isEmpty()) throw BusinessException.notFound("Không tìm thấy " + label);
        Map<String, Object> raw = rows.getFirst();
        Map<String, Object> mapped = new LinkedHashMap<>(raw);
        if (raw.containsKey("branch_id")) mapped.put("branchId", raw.get("branch_id"));
        if (raw.containsKey("from_branch_id")) mapped.put("fromBranchId", raw.get("from_branch_id"));
        if (raw.containsKey("to_branch_id")) mapped.put("toBranchId", raw.get("to_branch_id"));
        return mapped;
    }

    private void assertBranch(UUID tenantId, UUID branchId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM branches WHERE tenant_id = :tenant AND id = :branch",
                Map.of("tenant", tenantId, "branch", branchId), Integer.class);
        if (count == null || count == 0) throw BusinessException.notFound("Chi nhánh/Kho không tồn tại");
    }

    private void assertSku(UUID tenantId, UUID skuId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM product_variants WHERE tenant_id = :tenant AND id = :sku",
                Map.of("tenant", tenantId, "sku", skuId), Integer.class);
        if (count == null || count == 0) throw BusinessException.notFound("Biến thể SKU không tồn tại");
    }

    private static UUID parseUuid(Object raw, String field) {
        if (raw == null || raw.toString().isBlank()) throw BusinessException.badRequest(field + " là bắt buộc");
        try { return UUID.fromString(raw.toString().trim()); }
        catch (IllegalArgumentException e) { throw BusinessException.badRequest(field + " không đúng định dạng UUID"); }
    }

    private static int parseInt(Object raw, String field) {
        if (raw == null) throw BusinessException.badRequest(field + " là bắt buộc");
        try { return new BigDecimal(raw.toString().trim()).intValue(); }
        catch (Exception e) { throw BusinessException.badRequest(field + " phải là số nguyên"); }
    }

    private static BigDecimal parseDecimal(Object raw, String field) {
        if (raw == null) throw BusinessException.badRequest(field + " là bắt buộc");
        try { return new BigDecimal(raw.toString().trim()); }
        catch (Exception e) { throw BusinessException.badRequest(field + " phải là số hợp lệ"); }
    }

    private static String str(Object raw) { return raw == null ? null : raw.toString().trim(); }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asListOfMaps(Object raw) {
        if (!(raw instanceof List<?> list)) return List.of();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object el : list) {
            if (el instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
        }
        return out;
    }
}