import { useCallback, useEffect, useMemo, useState } from "react";
import reportApi from "@/infrastructure/api/reportApi";
import orderApi from "@/infrastructure/api/orderApi";
import inventoryApi from "@/infrastructure/api/inventoryApi";
import { extractList } from "@/infrastructure/api/productApi";
import "@/presentation/styles/ReportsPage.css";

const formatMoney = (value) =>
  new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
    maximumFractionDigits: 0,
  }).format(Number(value ?? 0));

const formatCompact = (value) =>
  new Intl.NumberFormat("vi-VN").format(Number(value ?? 0));

function ReportsPage() {
  const [period, setPeriod] = useState("30");
  const [channelFilter, setChannelFilter] = useState("ALL");
  const [branchFilter, setBranchFilter] = useState("");

  const [branches, setBranches] = useState([]);
  const [summary, setSummary] = useState({
    totalOrders: 0,
    netRevenue: 0,
    totalCogs: 0,
    grossProfit: 0,
    grossMargin: 0,
  });
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadReports = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const days = Number(period);
      const now = new Date();
      const from = new Date(now.getTime() - days * 24 * 60 * 60 * 1000).toISOString();

      const params = { from };
      if (branchFilter) params.branchId = branchFilter;
      if (channelFilter !== "ALL") params.channel = channelFilter;

      const [gpRes, ordersRes, branchesRes] = await Promise.all([
        reportApi.getGrossProfit(params),
        orderApi.getOrders({ limit: 200 }),
        inventoryApi.getBranches().catch(() => []),
      ]);

      const gp = gpRes?.data ?? gpRes ?? {};
      setSummary({
        totalOrders: Number(gp.totalOrders ?? 0),
        netRevenue: Number(gp.netRevenue ?? 0),
        totalCogs: Number(gp.totalCogs ?? 0),
        grossProfit: Number(gp.grossProfit ?? 0),
        grossMargin: Number(gp.grossMargin ?? 0),
      });

      setOrders(extractList(ordersRes));
      setBranches(extractList(branchesRes));
    } catch (err) {
      setError(
        err?.response?.data?.message ||
          err?.message ||
          "Không tải được dữ liệu báo cáo."
      );
    } finally {
      setLoading(false);
    }
  }, [period, channelFilter, branchFilter]);

  useEffect(() => {
    loadReports();
  }, [loadReports]);

  const completedInPeriod = useMemo(() => {
    const cutoff = Date.now() - Number(period) * 24 * 60 * 60 * 1000;
    return orders.filter((o) => {
      if (o.status !== "COMPLETED") return false;
      if (branchFilter && String(o.branchId) !== String(branchFilter)) return false;
      if (channelFilter !== "ALL" && o.channel !== channelFilter) return false;
      const t = Date.parse(o.createdAt);
      return Number.isFinite(t) ? t >= cutoff : true;
    });
  }, [orders, period, branchFilter, channelFilter]);

  const channelStats = useMemo(() => {
    const map = new Map();
    let totalRev = 0;
    for (const o of completedInPeriod) {
      const amt = Number(o.totalAmount ?? 0);
      totalRev += amt;
      map.set(o.channel, (map.get(o.channel) || 0) + amt);
    }
    const list = Array.from(map.entries()).map(([name, amount]) => ({
      name,
      amount,
      value: totalRev > 0 ? Math.round((amount / totalRev) * 100) : 0,
    }));
    list.sort((a, b) => b.amount - a.amount);
    return list;
  }, [completedInPeriod]);

  const chartBars = useMemo(() => {
    const days = Math.min(Number(period), 7);
    const buckets = [];
    const now = new Date();
    for (let i = days - 1; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
      const key = d.toISOString().slice(0, 10);
      const label = `${String(d.getDate()).padStart(2, "0")}/${String(d.getMonth() + 1).padStart(2, "0")}`;
      const rev = completedInPeriod
        .filter((o) => String(o.createdAt || "").startsWith(key))
        .reduce((sum, o) => sum + Number(o.totalAmount ?? 0), 0);
      buckets.push({ label, revenue: rev });
    }
    return buckets;
  }, [completedInPeriod, period]);

  const chartMax = Math.max(1, ...chartBars.map((item) => item.revenue));

  const exportReport = () => {
    const rows = [
      ["Chỉ số", "Giá trị"],
      ["Doanh thu thuần", summary.netRevenue],
      ["Giá vốn hàng bán (COGS)", summary.totalCogs],
      ["Lợi nhuận gộp", summary.grossProfit],
      ["Biên lợi nhuận gộp (%)", summary.grossMargin],
      ["Số đơn hoàn thành", summary.totalOrders],
      [],
      ["Kênh bán", "Tỷ trọng (%)", "Doanh thu"],
      ...channelStats.map((item) => [item.name, item.value, item.amount]),
    ];

    const csv = rows
      .map((row) =>
        row.map((value) => `"${String(value ?? "").replace(/"/g, '""')}"`).join(",")
      )
      .join("\n");

    const blob = new Blob(["\uFEFF" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `bao-cao-loi-nhuan-${period}-ngay.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="reports-page">
      <header className="rp-header">
        <div>
          <h1>Doanh thu & Lợi nhuận gộp</h1>
          <p>Số liệu thực tế từ các đơn hàng đã hoàn thành (COMPLETED) và giá vốn bình quân gia quyền.</p>
        </div>

        <button className="rp-export-btn" onClick={exportReport}>
          ↓ Xuất báo cáo CSV
        </button>
      </header>

      {error && (
        <div style={{ padding: "10px 14px", marginBottom: 14, borderRadius: 8, background: "#fef2f2", color: "#b91c1c" }}>
          {error}
        </div>
      )}

      <section className="rp-toolbar">
        <div>
          <span className="rp-toolbar-label">Khoảng thời gian</span>
          <div className="rp-periods">
            <button className={period === "7" ? "active" : ""} onClick={() => setPeriod("7")}>7 ngày</button>
            <button className={period === "30" ? "active" : ""} onClick={() => setPeriod("30")}>30 ngày</button>
            <button className={period === "90" ? "active" : ""} onClick={() => setPeriod("90")}>90 ngày</button>
          </div>
        </div>

        <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
          <select
            value={branchFilter}
            onChange={(e) => setBranchFilter(e.target.value)}
            style={{ padding: "6px 10px", borderRadius: 8, border: "1px solid #cbd5e1" }}
          >
            <option value="">Tất cả chi nhánh</option>
            {branches.map((b) => (
              <option key={b.id} value={b.id}>{b.name}</option>
            ))}
          </select>

          <span className="rp-updated">{loading ? "Đang tải..." : "Dữ liệu PostgreSQL"}</span>
        </div>
      </section>

      <section className="rp-stats">
        <div className="rp-stat-card">
          <div className="rp-stat-heading">
            <span>Doanh thu thuần</span>
            <span className="rp-stat-icon blue">↗</span>
          </div>
          <strong>{formatMoney(summary.netRevenue)}</strong>
          <small>Tổng doanh thu đơn COMPLETED</small>
        </div>

        <div className="rp-stat-card">
          <div className="rp-stat-heading">
            <span>Giá vốn hàng bán (COGS)</span>
            <span className="rp-stat-icon orange">▤</span>
          </div>
          <strong>{formatMoney(summary.totalCogs)}</strong>
          <small>Tính theo giá vốn bình quân</small>
        </div>

        <div className="rp-stat-card">
          <div className="rp-stat-heading">
            <span>Lợi nhuận gộp</span>
            <span className="rp-stat-icon green">↗</span>
          </div>
          <strong className="rp-green">{formatMoney(summary.grossProfit)}</strong>
          <small className="rp-growth positive">Biên lợi nhuận: {summary.grossMargin.toFixed(2)}%</small>
        </div>

        <div className="rp-stat-card">
          <div className="rp-stat-heading">
            <span>Đơn hoàn thành</span>
            <span className="rp-stat-icon purple">▦</span>
          </div>
          <strong>{formatCompact(summary.totalOrders)}</strong>
          <small>Đơn hàng đã ghi nhận doanh thu</small>
        </div>
      </section>

      <section className="rp-main-grid">
        <div className="rp-card rp-chart-card">
          <div className="rp-card-heading">
            <div>
              <h2>Biểu đồ doanh thu 7 ngày gần nhất</h2>
              <p>Doanh thu theo ngày từ các đơn đã hoàn thành</p>
            </div>
            <span className="rp-legend"><i /> Doanh thu</span>
          </div>

          <div className="rp-chart">
            <div className="rp-y-labels">
              <span>{formatCompact(chartMax)}</span>
              <span>{formatCompact(Math.round(chartMax * 0.75))}</span>
              <span>{formatCompact(Math.round(chartMax * 0.5))}</span>
              <span>{formatCompact(Math.round(chartMax * 0.25))}</span>
              <span>0</span>
            </div>

            <div className="rp-chart-content">
              <div className="rp-grid-lines">
                <i /><i /><i /><i /><i />
              </div>

              <div className="rp-bars">
                {chartBars.map((item) => (
                  <div className="rp-bar-column" key={item.label}>
                    <div className="rp-bar-track">
                      <div
                        className="rp-bar"
                        style={{ height: `${item.revenue > 0 ? Math.max(6, (item.revenue / chartMax) * 100) : 0}%` }}
                        title={`${item.label}: ${formatMoney(item.revenue)}`}
                      />
                    </div>
                    <span>{item.label}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        <div className="rp-card rp-channel-card">
          <div className="rp-card-heading">
            <div>
              <h2>Doanh thu theo kênh</h2>
              <p>Phân bổ doanh thu từng kênh bán</p>
            </div>
          </div>

          <label className="rp-channel-filter">
            Lọc kênh bán
            <select value={channelFilter} onChange={(e) => setChannelFilter(e.target.value)}>
              <option value="ALL">Tất cả kênh</option>
              <option value="POS">POS</option>
              <option value="ADMIN">ADMIN</option>
              <option value="SHOPEE">SHOPEE</option>
              <option value="TIKTOK">TIKTOK</option>
              <option value="LAZADA">LAZADA</option>
            </select>
          </label>

          <div className="rp-channel-list">
            {channelStats.length === 0 ? (
              <p style={{ color: "#64748b", fontSize: 14 }}>Chưa có đơn hàng hoàn thành trong kỳ.</p>
            ) : (
              channelStats.map((channel) => (
                <div className="rp-channel-item" key={channel.name}>
                  <div className="rp-channel-info">
                    <strong>{channel.name}</strong>
                    <span>{channel.value}%</span>
                  </div>
                  <div className="rp-progress">
                    <i style={{ width: `${channel.value}%` }} />
                  </div>
                  <small>{formatMoney(channel.amount)}</small>
                </div>
              ))
            )}
          </div>
        </div>
      </section>

      <section className="rp-card rp-products-card">
        <div className="rp-card-heading">
          <div>
            <h2>Đơn hàng hoàn thành trong kỳ</h2>
            <p>Danh sách đơn hàng đã tính vào doanh thu và giá vốn bên trên.</p>
          </div>
        </div>

        <div className="rp-table-wrap">
          <table className="rp-table">
            <thead>
              <tr>
                <th>Mã đơn</th>
                <th>Kênh bán</th>
                <th>Khách hàng</th>
                <th>Ngày tạo</th>
                <th>Doanh thu</th>
              </tr>
            </thead>
            <tbody>
              {completedInPeriod.length === 0 ? (
                <tr>
                  <td colSpan="5" style={{ textAlign: "center", color: "#64748b", padding: 16 }}>
                    Chưa có đơn hàng hoàn thành trong khoảng thời gian đã chọn.
                  </td>
                </tr>
              ) : (
                completedInPeriod.slice(0, 15).map((o) => (
                  <tr key={o.id}>
                    <td className="rp-sku"><strong>{o.orderCode || o.id}</strong></td>
                    <td>{o.channel}</td>
                    <td>{o.customerName || "Khách lẻ"}</td>
                    <td>{new Date(o.createdAt).toLocaleString("vi-VN")}</td>
                    <td className="rp-green"><strong>{formatMoney(o.totalAmount)}</strong></td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      <div className="rp-note">
        <span>ⓘ</span>
        Lưu ý: Chỉ các đơn hàng ở trạng thái <strong>COMPLETED</strong> (bao gồm đơn thanh toán POS và đơn sàn đã giao thành công) mới được hạch toán vào Doanh thu thuần, Giá vốn (COGS) và Lợi nhuận gộp.
      </div>
    </div>
  );
}

export default ReportsPage;