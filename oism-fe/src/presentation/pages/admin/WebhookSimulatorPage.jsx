import { useEffect, useState } from "react";
import orderApi from "@/infrastructure/api/orderApi";
import inventoryApi from "@/infrastructure/api/inventoryApi";
import { productApi, extractList } from "@/infrastructure/api/productApi";
import "@/presentation/styles/WebhookSimulatorPage.css";

const CHANNELS = ["SHOPEE", "TIKTOK", "LAZADA"];

function WebhookSimulatorPage() {
  const [branches, setBranches] = useState([]);
  const [skus, setSkus] = useState([]);

  const [channel, setChannel] = useState("SHOPEE");
  const [branchId, setBranchId] = useState("");
  const [skuId, setSkuId] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [externalOrderId, setExternalOrderId] = useState(`SHP-${Date.now()}`);

  const [payload, setPayload] = useState("");
  const [sending, setSending] = useState(false);
  const [result, setResult] = useState(null);
  const [history, setHistory] = useState([]);

  const buildPayloadJson = (ch, bId, sId, qty, extId) =>
    JSON.stringify(
      {
        externalOrderId: extId,
        branchId: bId || "00000000-0000-0000-0000-000000000000",
        customerName: `Khách hàng ${ch}`,
        customerPhone: "0901234567",
        discount: 0,
        items: [
          {
            skuId: sId || "00000000-0000-0000-0000-000000000000",
            quantity: Number(qty) || 1,
          },
        ],
      },
      null,
      2
    );

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [bRes, sRes] = await Promise.all([
          inventoryApi.getBranches(),
          productApi.getSkus(),
        ]);
        if (!active) return;
        const bList = extractList(bRes);
        const sList = extractList(sRes);
        setBranches(bList);
        setSkus(sList);
        const defaultB = bList[0]?.id || "";
        const defaultS = sList[0]?.id || "";
        const defaultExt = `SHP-${Date.now()}`;
        setBranchId(defaultB);
        setSkuId(defaultS);
        setExternalOrderId(defaultExt);
        setPayload(buildPayloadJson("SHOPEE", defaultB, defaultS, 1, defaultExt));
      } catch {
        setPayload(buildPayloadJson("SHOPEE", "", "", 1, externalOrderId));
      }
    })();
    return () => { active = false; };
  }, []);

  const syncFormToPayload = (nextChannel, nextBranch, nextSku, nextQty, nextExtId) => {
    setPayload(buildPayloadJson(nextChannel, nextBranch, nextSku, nextQty, nextExtId));
  };

  const handleChannelChange = (nextChannel) => {
    setChannel(nextChannel);
    const prefix = nextChannel === "TIKTOK" ? "TTK" : nextChannel === "LAZADA" ? "LZD" : "SHP";
    const nextExt = `${prefix}-${Date.now()}`;
    setExternalOrderId(nextExt);
    syncFormToPayload(nextChannel, branchId, skuId, quantity, nextExt);
  };

  const handleNewExternalId = () => {
    const prefix = channel === "TIKTOK" ? "TTK" : channel === "LAZADA" ? "LZD" : "SHP";
    const nextExt = `${prefix}-${Date.now()}`;
    setExternalOrderId(nextExt);
    syncFormToPayload(channel, branchId, skuId, quantity, nextExt);
  };

  const handleSend = async () => {
    let parsedPayload;
    try {
      parsedPayload = JSON.parse(payload);
    } catch {
      setResult({
        success: false,
        message: "JSON không hợp lệ. Vui lòng kiểm tra lại cú pháp Payload.",
      });
      return;
    }

    setSending(true);
    setResult(null);
    const endpoint = `/api/webhooks/${channel.toLowerCase()}/orders`;

    try {
      const response = await orderApi.simulateWebhook(channel, parsedPayload);
      const order = response?.data ?? response;
      const time = new Date().toLocaleString("vi-VN");
      const msg = `Đã đồng bộ đơn ${order?.orderCode || ""} (Trạng thái: ${order?.status || "RESERVED"}, External ID: ${order?.externalOrderId || parsedPayload.externalOrderId}).`;

      setResult({
        success: true,
        status: 200,
        message: msg,
        time,
      });

      setHistory((prev) => [
        {
          id: Date.now(),
          event: `${channel} · ${order?.orderCode || parsedPayload.externalOrderId}`,
          endpoint,
          status: 200,
          time,
        },
        ...prev,
      ]);
    } catch (err) {
      const time = new Date().toLocaleString("vi-VN");
      const statusCode = err?.response?.status || 400;
      const errMsg =
        err?.response?.data?.message ||
        err?.response?.data?.error ||
        err?.message ||
        "Webhook thất bại.";

      setResult({
        success: false,
        status: statusCode,
        message: errMsg,
        time,
      });

      setHistory((prev) => [
        {
          id: Date.now(),
          event: `${channel} · ${parsedPayload.externalOrderId || "ERROR"}`,
          endpoint,
          status: statusCode,
          time,
        },
        ...prev,
      ]);
    } finally {
      setSending(false);
    }
  };

  const handleReset = () => {
    handleNewExternalId();
    setResult(null);
  };

  return (
    <div className="webhook-page">
      <main className="webhook-main">
        <header className="webhook-header">
          <div>
            <h1>Webhook Simulator (Đơn hàng đa kênh)</h1>
            <p>
              Gửi Webhook thật từ sàn TMĐT (Shopee / TikTok / Lazada) xuống Backend để kiểm tra tạo đơn tự động, giữ tồn kho (RESERVED) và chống trùng lặp (Idempotency).
            </p>
          </div>
          <span className="webhook-badge">Live API</span>
        </header>

        <section className="webhook-card">
          <h2>Cấu hình Webhook đơn hàng</h2>

          <div className="webhook-field">
            <label>Kênh sàn TMĐT (Channel)</label>
            <select value={channel} onChange={(e) => handleChannelChange(e.target.value)}>
              {CHANNELS.map((item) => (
                <option key={item} value={item}>{item}</option>
              ))}
            </select>
          </div>

          <div className="webhook-field">
            <label>Chi nhánh nhận đơn (Branch)</label>
            <select
              value={branchId}
              onChange={(e) => {
                setBranchId(e.target.value);
                syncFormToPayload(channel, e.target.value, skuId, quantity, externalOrderId);
              }}
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name} ({b.code})</option>
              ))}
            </select>
          </div>

          <div className="webhook-field">
            <label>Sản phẩm đặt mua (SKU)</label>
            <select
              value={skuId}
              onChange={(e) => {
                setSkuId(e.target.value);
                syncFormToPayload(channel, branchId, e.target.value, quantity, externalOrderId);
              }}
            >
              {skus.map((s) => (
                <option key={s.id} value={s.id}>{s.skuCode} - {s.productName || "Sản phẩm"}</option>
              ))}
            </select>
          </div>

          <div className="webhook-field">
            <label>Số lượng đặt</label>
            <input
              type="number"
              min="1"
              value={quantity}
              onChange={(e) => {
                setQuantity(e.target.value);
                syncFormToPayload(channel, branchId, skuId, e.target.value, externalOrderId);
              }}
            />
          </div>

          <div className="webhook-field">
            <label>Endpoint URL</label>
            <input value={`POST /api/webhooks/${channel.toLowerCase()}/orders`} disabled />
          </div>

          <div className="webhook-field">
            <label>JSON Payload (Có thể chỉnh sửa trực tiếp hoặc giữ nguyên externalOrderId để test chống trùng đơn)</label>
            <textarea
              value={payload}
              onChange={(e) => setPayload(e.target.value)}
              spellCheck="false"
            />
          </div>

          <div className="webhook-actions">
            <button type="button" className="webhook-reset" onClick={handleNewExternalId}>
              Sinh mã đơn sàn mới
            </button>
            <button type="button" className="webhook-reset" onClick={handleReset}>
              Đặt lại
            </button>
            <button type="button" className="webhook-send" onClick={handleSend} disabled={sending}>
              {sending ? "Đang gửi Webhook..." : "Gửi Webhook thật"}
            </button>
          </div>
        </section>

        {result && (
          <section className="webhook-card webhook-result">
            <h2>Kết quả phản hồi từ Backend</h2>
            <div className="webhook-result-row">
              <span>Trạng thái</span>
              <strong className={result.success ? "success" : "error"}>
                {result.success ? `HTTP ${result.status}` : `Lỗi HTTP ${result.status || 400}`}
              </strong>
            </div>
            <div className="webhook-result-row">
              <span>Thông báo</span>
              <strong>{result.message}</strong>
            </div>
            {result.time && (
              <div className="webhook-result-row">
                <span>Thời gian</span>
                <strong>{result.time}</strong>
              </div>
            )}
          </section>
        )}

        <section className="webhook-card">
          <h2>Lịch sử gửi Webhook trong phiên</h2>
          {history.length === 0 ? (
            <div className="webhook-empty">Chưa có lịch sử gửi Webhook.</div>
          ) : (
            <div className="webhook-table-wrapper">
              <table className="webhook-table">
                <thead>
                  <tr>
                    <th>Sự kiện / Mã đơn</th>
                    <th>Endpoint</th>
                    <th>Thời gian</th>
                    <th>Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {history.map((item) => (
                    <tr key={item.id}>
                      <td>{item.event}</td>
                      <td>{item.endpoint}</td>
                      <td>{item.time}</td>
                      <td>
                        <span className="webhook-status">HTTP {item.status}</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </main>
    </div>
  );
}

export default WebhookSimulatorPage;