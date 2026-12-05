import { useCallback, useEffect, useMemo, useState } from "react";
import orderApi from "@/infrastructure/api/orderApi";
import inventoryApi from "@/infrastructure/api/inventoryApi";
import { productApi, extractList } from "@/infrastructure/api/productApi";
import "@/presentation/styles/OrdersPage.css";

const STATUS_META = {
  DRAFT: { label: "Nháp", badge: "pending" },
  RESERVED: { label: "Chờ xử lý (Giữ tồn)", badge: "pending" },
  CONFIRMED: { label: "Đã xác nhận", badge: "shipping" },
  COMPLETED: { label: "Hoàn thành", badge: "completed" },
  CANCELLED: { label: "Đã hủy", badge: "cancelled" },
};

const formatMoney = (amount) =>
  new Intl.NumberFormat("vi-VN").format(Number(amount ?? 0)) + "đ";

const formatDateTime = (iso) => {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return new Intl.DateTimeFormat("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(d);
};

const getErrorMessage = (err) =>
  err?.response?.data?.message ||
  err?.response?.data?.error ||
  err?.message ||
  "Thao tác thất bại.";

function OrdersPage() {
  const [orders, setOrders] = useState([]);
  const [branches, setBranches] = useState([]);
  const [skus, setSkus] = useState([]);
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState("ALL");
  const [channelFilter, setChannelFilter] = useState("ALL");

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [actionLoading, setActionLoading] = useState(false);

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newOrder, setNewOrder] = useState({
    branchId: "",
    channel: "ADMIN",
    customerName: "",
    customerPhone: "",
    discount: 0,
    skuId: "",
    quantity: 1,
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [ordersRes, branchesRes, skusRes] = await Promise.all([
        orderApi.getOrders({ limit: 200 }),
        inventoryApi.getBranches().catch(() => []),
        productApi.getSkus().catch(() => []),
      ]);
      const orderList = extractList(ordersRes);
      const branchList = extractList(branchesRes);
      const skuList = extractList(skusRes);

      setOrders(orderList);
      setBranches(branchList);
      setSkus(skuList);

      setNewOrder((prev) => ({
        ...prev,
        branchId: prev.branchId || branchList[0]?.id || "",
        skuId: prev.skuId || skuList[0]?.id || "",
      }));
    } catch (err) {
      setError("Không tải được danh sách đơn hàng: " + getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const branchMap = useMemo(
    () => new Map(branches.map((b) => [String(b.id), b.name])),
    [branches]
  );

  const skuMap = useMemo(
    () => new Map(skus.map((s) => [String(s.id), s])),
    [skus]
  );

  const filteredOrders = useMemo(() => {
    const kw = keyword.trim().toLowerCase();
    return orders.filter((order) => {
      const code = String(order.orderCode || order.id || "").toLowerCase();
      const customer = String(order.customerName || "").toLowerCase();
      const matchKeyword = !kw || code.includes(kw) || customer.includes(kw);
      const matchStatus = status === "ALL" || order.status === status;
      const matchChannel = channelFilter === "ALL" || order.channel === channelFilter;
      return matchKeyword && matchStatus && matchChannel;
    });
  }, [orders, keyword, status, channelFilter]);

  const stats = useMemo(() => {
    const total = orders.length;
    const reserved = orders.filter((o) => o.status === "RESERVED").length;
    const confirmed = orders.filter((o) => o.status === "CONFIRMED").length;
    const completed = orders.filter((o) => o.status === "COMPLETED").length;
    return [
      { title: "Tổng đơn hàng", value: String(total), note: "Tất cả kênh", color: "blue" },
      { title: "Chờ xử lý (Giữ tồn)", value: String(reserved), note: "RESERVED", color: "orange" },
      { title: "Đã xác nhận", value: String(confirmed), note: "CONFIRMED", color: "blue" },
      { title: "Đã hoàn thành", value: String(completed), note: "COMPLETED", color: "green" },
    ];
  }, [orders]);

  const handleExport = () => {
    if (filteredOrders.length === 0) {
      alert("Không có đơn hàng để xuất báo cáo.");
      return;
    }
    const headers = ["STT", "Mã đơn", "Chi nhánh", "Kênh bán", "Khách hàng", "Ngày tạo", "Tổng tiền", "Trạng thái"];
    const rows = filteredOrders.map((order, index) => [
      index + 1,
      order.orderCode || order.id,
      branchMap.get(String(order.branchId)) || order.branchId,
      order.channel,
      order.customerName || "Khách lẻ",
      formatDateTime(order.createdAt),
      order.totalAmount ?? 0,
      STATUS_META[order.status]?.label || order.status,
    ]);
    const escapeCSV = (value) => `"${String(value ?? "").replace(/"/g, '""')}"`;
    const csvContent = [
      headers.map(escapeCSV).join(","),
      ...rows.map((row) => row.map(escapeCSV).join(",")),
    ].join("\n");
    const blob = new Blob(["\uFEFF" + csvContent], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `Bao-cao-don-hang-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  };

  const handleOpenCreate = () => {
    setError("");
    setSuccess("");
    setNewOrder({
      branchId: branches[0]?.id || "",
      channel: "ADMIN",
      customerName: "",
      customerPhone: "",
      discount: 0,
      skuId: skus[0]?.id || "",
      quantity: 1,
    });
    setShowCreateModal(true);
  };

  const handleCreateOrder = async (e) => {
    e.preventDefault();
    if (!newOrder.branchId || !newOrder.skuId || Number(newOrder.quantity) <= 0) {
      setError("Vui lòng chọn chi nhánh, sản phẩm và số lượng hợp lệ.");
      return;
    }
    setActionLoading(true);
    setError("");
    try {
      const createdRes = await orderApi.createOrder({
        branchId: newOrder.branchId,
        channel: newOrder.channel,
        customerName: newOrder.customerName.trim() || "Khách đặt hàng",
        customerPhone: newOrder.customerPhone.trim() || null,
        discount: Number(newOrder.discount || 0),
        items: [{ skuId: newOrder.skuId, quantity: Number(newOrder.quantity) }],
      });
      const created = createdRes?.data ?? createdRes;
      setShowCreateModal(false);
      setSuccess(`Đã tạo đơn hàng ${created?.orderCode || ""} (Trạng thái: RESERVED - đã giữ tồn kho).`);
      await loadData();
    } catch (err) {
      setError("Không thể tạo đơn hàng: " + getErrorMessage(err));
    } finally {
      setActionLoading(false);
    }
  };

  const handleSelectOrder = async (order) => {
    setSelectedOrder(order);
    setDetailLoading(true);
    try {
      const detailRes = await orderApi.getOrderById(order.id);
      setSelectedOrder(detailRes?.data ?? detailRes);
    } catch {
      // Giữ thông tin cơ bản nếu lỗi tải chi tiết
    } finally {
      setDetailLoading(false);
    }
  };

  const handleTransition = async (nextStatus, confirmText) => {
    if (!selectedOrder?.id) return;
    if (confirmText && !window.confirm(confirmText)) return;
    setActionLoading(true);
    setError("");
    try {
      const updatedRes = await orderApi.updateStatus(selectedOrder.id, nextStatus);
      const updated = updatedRes?.data ?? updatedRes;
      setSelectedOrder(updated);
      setSuccess(`Đã chuyển trạng thái đơn ${updated?.orderCode || ""} sang ${nextStatus}.`);
      await loadData();
    } catch (err) {
      setError("Không thể cập nhật trạng thái đơn: " + getErrorMessage(err));
    } finally {
      setActionLoading(false);
    }
  };

  const selectedSkuObj = skuMap.get(String(newOrder.skuId));
  const estimatedSubtotal = Number(selectedSkuObj?.retailPrice ?? 0) * Number(newOrder.quantity || 0);

  return (
    <div className="orders-page">
      <main className="orders-main">
        <header className="orders-header">
          <div>
            <h1>Quản lý đơn hàng</h1>
            <p>Theo dõi, xác nhận giữ tồn, hoàn thành và quản lý đơn hàng đa kênh.</p>
          </div>

          <div className="orders-header-actions">
            <button type="button" className="btn-export" onClick={loadData} disabled={loading}>
              ↻ Làm mới
            </button>
            <button type="button" className="btn-export" onClick={handleExport}>
              Xuất báo cáo
            </button>
            <button type="button" className="btn-create" onClick={handleOpenCreate}>
              + Tạo đơn hàng
            </button>
          </div>
        </header>

        {error && (
          <div style={{ padding: "10px 14px", marginBottom: 14, borderRadius: 8, background: "#fef2f2", color: "#b91c1c" }}>
            {error}
          </div>
        )}
        {success && (
          <div style={{ padding: "10px 14px", marginBottom: 14, borderRadius: 8, background: "#f0fdf4", color: "#15803d" }}>
            {success}
          </div>
        )}

        <section className="orders-stats">
          {stats.map((item) => (
            <div className="orders-stat-card" key={item.title}>
              <span>{item.title}</span>
              <strong className={item.color}>{item.value}</strong>
              <small>{item.note}</small>
            </div>
          ))}
        </section>

        <section className="orders-filters">
          <input
            type="text"
            placeholder="⌕  Tìm theo mã đơn hàng hoặc tên khách..."
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />

          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="ALL">Tất cả trạng thái</option>
            <option value="RESERVED">Chờ xử lý (RESERVED)</option>
            <option value="CONFIRMED">Đã xác nhận (CONFIRMED)</option>
            <option value="COMPLETED">Hoàn thành (COMPLETED)</option>
            <option value="CANCELLED">Đã hủy (CANCELLED)</option>
          </select>

          <select value={channelFilter} onChange={(e) => setChannelFilter(e.target.value)}>
            <option value="ALL">Tất cả kênh bán</option>
            <option value="POS">POS</option>
            <option value="ADMIN">ADMIN</option>
            <option value="SHOPEE">SHOPEE</option>
            <option value="TIKTOK">TIKTOK</option>
            <option value="LAZADA">LAZADA</option>
          </select>

          <button
            type="button"
            className="btn-filter"
            onClick={() => {
              setKeyword("");
              setStatus("ALL");
              setChannelFilter("ALL");
            }}
          >
            Đặt lại
          </button>
        </section>

        <section className="orders-table-wrapper">
          <table className="orders-table">
            <thead>
              <tr>
                <th>STT</th>
                <th>Mã đơn</th>
                <th>Chi nhánh</th>
                <th>Kênh bán</th>
                <th>Khách hàng</th>
                <th>Ngày tạo</th>
                <th>Tổng tiền</th>
                <th>Trạng thái</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="8" className="empty-orders">Đang tải danh sách đơn hàng...</td>
                </tr>
              ) : filteredOrders.length > 0 ? (
                filteredOrders.map((order, index) => {
                  const meta = STATUS_META[order.status] || { label: order.status, badge: "pending" };
                  return (
                    <tr
                      key={order.id}
                      onClick={() => handleSelectOrder(order)}
                      style={{ cursor: "pointer" }}
                    >
                      <td>{index + 1}</td>
                      <td><strong>{order.orderCode || order.id}</strong></td>
                      <td>{branchMap.get(String(order.branchId)) || "—"}</td>
                      <td>{order.channel}</td>
                      <td>{order.customerName || "Khách lẻ"}</td>
                      <td>{formatDateTime(order.createdAt)}</td>
                      <td>{formatMoney(order.totalAmount)}</td>
                      <td>
                        <span className={`status-badge ${meta.badge}`}>{meta.label}</span>
                      </td>
                    </tr>
                  );
                })
              ) : (
                <tr>
                  <td colSpan="8" className="empty-orders">Không tìm thấy đơn hàng phù hợp.</td>
                </tr>
              )}
            </tbody>
          </table>
        </section>
      </main>

      {showCreateModal && (
        <div className="order-modal-overlay" onClick={() => !actionLoading && setShowCreateModal(false)}>
          <div className="order-modal" onClick={(e) => e.stopPropagation()}>
            <h2>Tạo đơn hàng mới</h2>

            <form onSubmit={handleCreateOrder}>
              <div className="order-form-group">
                <label>Chi nhánh xuất kho *</label>
                <select
                  value={newOrder.branchId}
                  onChange={(e) => setNewOrder({ ...newOrder, branchId: e.target.value })}
                  required
                >
                  {branches.map((b) => (
                    <option key={b.id} value={b.id}>{b.name} ({b.code})</option>
                  ))}
                </select>
              </div>

              <div className="order-form-group">
                <label>Kênh bán *</label>
                <select
                  value={newOrder.channel}
                  onChange={(e) => setNewOrder({ ...newOrder, channel: e.target.value })}
                >
                  <option value="ADMIN">ADMIN (Đơn đặt trực tiếp)</option>
                  <option value="SHOPEE">SHOPEE</option>
                  <option value="TIKTOK">TIKTOK</option>
                  <option value="LAZADA">LAZADA</option>
                  <option value="POS">POS</option>
                </select>
              </div>

              <div className="order-form-group">
                <label>Sản phẩm (SKU) *</label>
                <select
                  value={newOrder.skuId}
                  onChange={(e) => setNewOrder({ ...newOrder, skuId: e.target.value })}
                  required
                >
                  {skus.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.skuCode} - {s.productName || "Sản phẩm"} ({formatMoney(s.retailPrice)})
                    </option>
                  ))}
                </select>
              </div>

              <div className="order-form-group">
                <label>Số lượng *</label>
                <input
                  type="number"
                  min="1"
                  value={newOrder.quantity}
                  onChange={(e) => setNewOrder({ ...newOrder, quantity: e.target.value })}
                  required
                />
              </div>

              <div className="order-form-group">
                <label>Tên khách hàng</label>
                <input
                  type="text"
                  placeholder="Nhập tên khách hàng..."
                  value={newOrder.customerName}
                  onChange={(e) => setNewOrder({ ...newOrder, customerName: e.target.value })}
                />
              </div>

              <div className="order-form-group">
                <label>Giảm giá (VNĐ)</label>
                <input
                  type="number"
                  min="0"
                  value={newOrder.discount}
                  onChange={(e) => setNewOrder({ ...newOrder, discount: e.target.value })}
                />
              </div>

              <p style={{ margin: "8px 0 14px", fontWeight: 600 }}>
                Tạm tính dự kiến: {formatMoney(Math.max(0, estimatedSubtotal - Number(newOrder.discount || 0)))}
              </p>

              <div className="order-modal-actions">
                <button type="submit" className="btn-approve" disabled={actionLoading}>
                  {actionLoading ? "Đang tạo..." : "Tạo đơn & Giữ tồn"}
                </button>
                <button type="button" onClick={() => setShowCreateModal(false)} disabled={actionLoading}>
                  Đóng
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {selectedOrder && (
        <div className="order-modal-overlay" onClick={() => !actionLoading && setSelectedOrder(null)}>
          <div className="order-modal" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 560 }}>
            <h2>Chi tiết đơn hàng</h2>

            <p><strong>Mã đơn:</strong> {selectedOrder.orderCode || selectedOrder.id}</p>
            <p><strong>Chi nhánh:</strong> {branchMap.get(String(selectedOrder.branchId)) || selectedOrder.branchId}</p>
            <p><strong>Kênh bán:</strong> {selectedOrder.channel}</p>
            {selectedOrder.externalOrderId && (
              <p><strong>Mã đơn sàn (External ID):</strong> {selectedOrder.externalOrderId}</p>
            )}
            <p><strong>Khách hàng:</strong> {selectedOrder.customerName || "Khách lẻ"}</p>
            <p><strong>Ngày tạo:</strong> {formatDateTime(selectedOrder.createdAt)}</p>
            <p><strong>Tổng tiền:</strong> {formatMoney(selectedOrder.totalAmount)}</p>
            <p><strong>Trạng thái:</strong> {STATUS_META[selectedOrder.status]?.label || selectedOrder.status}</p>

            {detailLoading ? (
              <p>Đang tải danh sách sản phẩm...</p>
            ) : Array.isArray(selectedOrder.items) && selectedOrder.items.length > 0 ? (
              <div style={{ marginTop: 12, marginBottom: 12 }}>
                <strong>Sản phẩm trong đơn:</strong>
                <ul style={{ marginTop: 6, paddingLeft: 18 }}>
                  {selectedOrder.items.map((item, idx) => {
                    const sku = skuMap.get(String(item.skuId));
                    return (
                      <li key={idx} style={{ marginBottom: 4 }}>
                        {sku ? `${sku.skuCode} (${sku.productName || ""})` : item.skuId} — SL: <strong>{item.quantity}</strong> × {formatMoney(item.unitPrice)}
                        {item.costPrice != null && ` (Giá vốn: ${formatMoney(item.costPrice)})`}
                      </li>
                    );
                  })}
                </ul>
              </div>
            ) : null}

            <div className="order-modal-actions">
              {selectedOrder.status === "RESERVED" && (
                <>
                  <button
                    type="button"
                    className="btn-approve"
                    disabled={actionLoading}
                    onClick={() => handleTransition("CONFIRMED")}
                  >
                    Xác nhận xuất kho (CONFIRMED)
                  </button>
                  <button
                    type="button"
                    className="btn-cancel"
                    disabled={actionLoading}
                    onClick={() =>
                      handleTransition("CANCELLED", "Hủy đơn hàng này và giải phóng tồn kho đang giữ?")
                    }
                  >
                    Hủy đơn
                  </button>
                </>
              )}

              {selectedOrder.status === "CONFIRMED" && (
                <>
                  <button
                    type="button"
                    className="btn-approve"
                    disabled={actionLoading}
                    onClick={() => handleTransition("COMPLETED")}
                  >
                    Hoàn thành đơn (COMPLETED)
                  </button>
                  <button
                    type="button"
                    className="btn-cancel"
                    disabled={actionLoading}
                    onClick={() =>
                      handleTransition("CANCELLED", "Hủy đơn đã xác nhận và hoàn hàng về kho?")
                    }
                  >
                    Hủy & Hoàn kho
                  </button>
                </>
              )}

              <button type="button" className="btn-print" onClick={() => window.print()}>
                In phiếu
              </button>
              <button type="button" onClick={() => setSelectedOrder(null)} disabled={actionLoading}>
                Đóng
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default OrdersPage;