import { useCallback, useEffect, useMemo, useState } from "react";
import reportApi from "@/infrastructure/api/reportApi";
import orderApi from "@/infrastructure/api/orderApi";
import inventoryApi from "@/infrastructure/api/inventoryApi";
import { productApi, extractList } from "@/infrastructure/api/productApi";
import "@/presentation/styles/OverviewPage.css";

const formatMoney = (amount) =>
  new Intl.NumberFormat("vi-VN").format(Number(amount ?? 0)) + "đ";

const STATUS_LABELS = {
  RESERVED: { label: "Chờ xử lý", cls: "pending" },
  CONFIRMED: { label: "Đã xác nhận", cls: "shipping" },
  COMPLETED: { label: "Hoàn thành", cls: "completed" },
  CANCELLED: { label: "Đã hủy", cls: "cancelled" },
};

function OverviewPage() {
  const [period, setPeriod] = useState("7");
  const [grossProfit, setGrossProfit] = useState({ netRevenue: 0, grossProfit: 0, totalOrders: 0 });
  const [orders, setOrders] = useState([]);
  const [productsCount, setProductsCount] = useState(0);
  const [stocks, setStocks] = useState([]);
  const [lowStockCount, setLowStockCount] = useState(0);

  const loadOverview = useCallback(async () => {
    try {
      const days = Number(period);
      const from = new Date(Date.now() - days * 24 * 60 * 60 * 1000).toISOString();
      const [gpRes, ordRes, prodRes, stockRes, lowRes] = await Promise.all([
        reportApi.getGrossProfit({ from }).catch(() => ({})),
        orderApi.getOrders({ limit: 200 }).catch(() => []),
        productApi.getProducts().catch(() => []),
        inventoryApi.getInventoryStock().catch(() => []),
        reportApi.getLowStock().catch(() => []),
      ]);
      const gp = gpRes?.data ?? gpRes ?? {};
      setGrossProfit({
        netRevenue: Number(gp.netRevenue ?? 0),
        grossProfit: Number(gp.grossProfit ?? 0),
        totalOrders: Number(gp.totalOrders ?? 0),
      });
      setOrders(extractList(ordRes));
      setProductsCount(extractList(prodRes).length);
      setStocks(extractList(stockRes));
      setLowStockCount(extractList(lowRes).length);
    } catch {
      // Giữ trạng thái mặc định nếu chưa có dữ liệu
    }
  }, [period]);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  const totalOnHand = useMemo(
    () => stocks.reduce((sum, s) => sum + Number(s.onHand ?? 0), 0),
    [stocks]
  );

  const outOfStockCount = useMemo(
    () => stocks.filter((s) => Number(s.available ?? (s.onHand - s.reserved)) <= 0).length,
    [stocks]
  );

  const stats = [
    {
      title: "Doanh thu thuần",
      value: formatMoney(grossProfit.netRevenue),
      change: `Lãi gộp: ${formatMoney(grossProfit.grossProfit)}`,
      note: `${period} ngày qua`,
      icon: "₫",
      color: "blue",
    },
    {
      title: "Tổng đơn hàng",
      value: orders.length.toLocaleString("vi-VN"),
      change: `${grossProfit.totalOrders} hoàn thành`,
      note: "Toàn hệ thống",
      icon: "▤",
      color: "purple",
    },
    {
      title: "Sản phẩm",
      value: productsCount.toLocaleString("vi-VN"),
      change: `${stocks.length} dòng tồn kho`,
      note: "Đang quản lý",
      icon: "▣",
      color: "orange",
    },
    {
      title: "Tổng tồn kho",
      value: totalOnHand.toLocaleString("vi-VN"),
      change: `${lowStockCount} SKU tồn thấp`,
      note: "Cần theo dõi",
      icon: "▦",
      color: "green",
    },
  ];

  const orderStats = useMemo(() => [
    { label: "Chờ xử lý (RESERVED)", value: orders.filter((o) => o.status === "RESERVED").length, color: "pending" },
    { label: "Đã xác nhận (CONFIRMED)", value: orders.filter((o) => o.status === "CONFIRMED").length, color: "shipping" },
    { label: "Hoàn thành (COMPLETED)", value: orders.filter((o) => o.status === "COMPLETED").length, color: "completed" },
    { label: "Đã hủy (CANCELLED)", value: orders.filter((o) => o.status === "CANCELLED").length, color: "cancelled" },
  ], [orders]);

  const revenueData = useMemo(() => {
    const list = [];
    const now = new Date();
    for (let i = 6; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
      const key = d.toISOString().slice(0, 10);
      const label = `${String(d.getDate()).padStart(2, "0")}/${String(d.getMonth() + 1).padStart(2, "0")}`;
      const rev = orders
        .filter((o) => o.status === "COMPLETED" && String(o.createdAt || "").startsWith(key))
        .reduce((sum, o) => sum + Number(o.totalAmount ?? 0), 0);
      list.push({ label, revenue: rev });
    }
    return list;
  }, [orders]);

  const maxRevenue = useMemo(
    () => Math.max(1, ...revenueData.map((item) => item.revenue)),
    [revenueData]
  );

  const channelRatio = useMemo(() => {
    const total = orders.length || 1;
    const posCount = orders.filter((o) => o.channel === "POS").length;
    const onlineCount = orders.length - posCount;
    return {
      pos: orders.length === 0 ? 0 : Math.round((posCount / total) * 100),
      online: orders.length === 0 ? 0 : Math.round((onlineCount / total) * 100),
    };
  }, [orders]);

  return (
    <div className="overview-page">
      <header className="overview-header">
        <div>
          <h1>Tổng quan hệ thống OISM</h1>
          <p>Theo dõi tình hình kinh doanh đa kênh và hoạt động tồn kho thời gian thực.</p>
        </div>

        <div className="overview-header-right">
          <span className="overview-date">Ngày {new Date().toLocaleDateString("vi-VN")}</span>
          <select value={period} onChange={(e) => setPeriod(e.target.value)} aria-label="Chọn khoảng thời gian">
            <option value="7">7 ngày qua</option>
            <option value="30">30 ngày qua</option>
            <option value="90">90 ngày qua</option>
          </select>
        </div>
      </header>

      <section className="overview-stats">
        {stats.map((item) => (
          <article className="overview-stat-card" key={item.title}>
            <div className="overview-stat-top">
              <span>{item.title}</span>
              <div className={`overview-stat-icon ${item.color}`}>{item.icon}</div>
            </div>
            <strong className="overview-stat-value">{item.value}</strong>
            <div className="overview-stat-bottom">
              <span className="overview-stat-change">{item.change}</span>
              <span>{item.note}</span>
            </div>
          </article>
        ))}
      </section>

      <section className="overview-main-grid">
        <article className="overview-panel overview-revenue-panel">
          <div className="overview-panel-header">
            <div>
              <h2>Doanh thu 7 ngày gần nhất</h2>
              <p>Đơn hàng đã hoàn thành (COMPLETED)</p>
            </div>
            <span className="overview-panel-total">{formatMoney(grossProfit.netRevenue)}</span>
          </div>

          <div className="overview-chart">
            <div className="overview-chart-y">
              <span>{Math.round(maxRevenue / 1000)}k</span>
              <span>{Math.round((maxRevenue * 0.75) / 1000)}k</span>
              <span>{Math.round((maxRevenue * 0.5) / 1000)}k</span>
              <span>{Math.round((maxRevenue * 0.25) / 1000)}k</span>
              <span>0</span>
            </div>

            <div className="overview-chart-content">
              <div className="overview-chart-grid">
                <span /><span /><span /><span /><span />
              </div>

              <div className="overview-bars">
                {revenueData.map((item) => (
                  <div className="overview-bar-group" key={item.label}>
                    <div className="overview-bar-track">
                      <div
                        className="overview-bar"
                        style={{ height: `${item.revenue > 0 ? Math.max(6, (item.revenue / maxRevenue) * 100) : 0}%` }}
                        title={`${item.label}: ${formatMoney(item.revenue)}`}
                      />
                    </div>
                    <span>{item.label}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>

          <div className="overview-chart-legend">
            <span className="overview-legend-dot" />
            Doanh thu thực tế (VNĐ)
          </div>
        </article>

        <article className="overview-panel overview-order-panel">
          <div className="overview-panel-header">
            <div>
              <h2>Trạng thái đơn hàng</h2>
              <p>Tổng quan đơn hàng trong hệ thống</p>
            </div>
          </div>

          <div className="overview-order-total">
            <strong>{orders.length.toLocaleString("vi-VN")}</strong>
            <span>Tổng đơn hàng</span>
          </div>

          <div className="overview-order-list">
            {orderStats.map((item) => (
              <div className="overview-order-item" key={item.label}>
                <div className="overview-order-label">
                  <span className={`overview-order-dot ${item.color}`} />
                  <span>{item.label}</span>
                </div>
                <strong>{item.value.toLocaleString("vi-VN")}</strong>
              </div>
            ))}
          </div>
        </article>
      </section>

      <section className="overview-bottom-grid">
        <article className="overview-panel overview-inventory-panel">
          <div className="overview-panel-header">
            <div>
              <h2>Tình hình tồn kho</h2>
              <p>Thống kê theo các dòng SKU tại chi nhánh</p>
            </div>
          </div>

          <div className="overview-inventory-summary">
            <div className="overview-inventory-number">
              <strong>{stocks.length}</strong>
              <span>Dòng tồn kho</span>
            </div>
            <div className="overview-inventory-number">
              <strong className="inventory-warning">{lowStockCount}</strong>
              <span>Sắp hết hàng</span>
            </div>
            <div className="overview-inventory-number">
              <strong className="inventory-danger">{outOfStockCount}</strong>
              <span>Đã hết hàng</span>
            </div>
          </div>

          <div className="overview-stock-progress">
            <div className="overview-stock-progress-bar">
              <span className="stock-normal" />
              <span className="stock-low" />
              <span className="stock-out" />
            </div>
            <div className="overview-stock-legend">
              <span><i className="stock-normal-dot" /> Đủ hàng</span>
              <span><i className="stock-low-dot" /> Sắp hết</span>
              <span><i className="stock-out-dot" /> Hết hàng</span>
            </div>
          </div>
        </article>

        <article className="overview-panel overview-channel-panel">
          <div className="overview-panel-header">
            <div>
              <h2>Kênh bán hàng</h2>
              <p>Tỷ trọng đơn hàng theo kênh</p>
            </div>
          </div>

          <div className="overview-channel-row">
            <div className="overview-channel-info">
              <span>Đơn sàn TMĐT / Admin</span>
              <strong>{channelRatio.online}%</strong>
            </div>
            <div className="overview-channel-track">
              <span className="website-channel" style={{ width: `${channelRatio.online}%` }} />
            </div>
          </div>

          <div className="overview-channel-row">
            <div className="overview-channel-info">
              <span>POS tại cửa hàng</span>
              <strong>{channelRatio.pos}%</strong>
            </div>
            <div className="overview-channel-track">
              <span className="pos-channel" style={{ width: `${channelRatio.pos}%` }} />
            </div>
          </div>
        </article>
      </section>

      <section className="overview-panel overview-recent-panel">
        <div className="overview-panel-header">
          <div>
            <h2>Đơn hàng gần đây</h2>
            <p>Các đơn hàng mới nhất được ghi nhận trong PostgreSQL</p>
          </div>
        </div>

        <div className="overview-table-wrapper">
          <table className="overview-table">
            <thead>
              <tr>
                <th>Mã đơn hàng</th>
                <th>Khách hàng</th>
                <th>Kênh bán</th>
                <th>Ngày tạo</th>
                <th>Tổng tiền</th>
                <th>Trạng thái</th>
              </tr>
            </thead>
            <tbody>
              {orders.length === 0 ? (
                <tr>
                  <td colSpan="6" style={{ textAlign: "center", color: "#64748b", padding: 16 }}>
                    Chưa có đơn hàng nào trong hệ thống.
                  </td>
                </tr>
              ) : (
                orders.slice(0, 6).map((order) => {
                  const st = STATUS_LABELS[order.status] || { label: order.status, cls: "pending" };
                  return (
                    <tr key={order.id}>
                      <td className="overview-order-id">{order.orderCode || order.id}</td>
                      <td>{order.customerName || "Khách lẻ"}</td>
                      <td>{order.channel}</td>
                      <td>{new Date(order.createdAt).toLocaleString("vi-VN")}</td>
                      <td>{formatMoney(order.totalAmount)}</td>
                      <td>
                        <span className={`overview-status ${st.cls}`}>{st.label}</span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

export default OverviewPage;