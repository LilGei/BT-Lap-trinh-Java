import { useCallback, useEffect, useState } from "react";
import orderApi from "@/infrastructure/api/orderApi";
import formatMoney from "./formatMoney";
import "@/presentation/styles/CartCheckoutModal.css";

const formatReceiptDateTime = (dateTime) =>
  new Intl.DateTimeFormat("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(new Date(dateTime));

function CartCheckoutModal({
  items,
  subtotal,
  vat,
  discount,
  total,
  selectedCustomer,
  shopInfo,
  branchId,
  onPaymentComplete,
  onClose,
}) {
  const [checkoutStatus, setCheckoutStatus] = useState("payment");
  const [paymentMethod, setPaymentMethod] = useState("cash");
  const [cashReceived, setCashReceived] = useState(String(total));
  const [orderNumber, setOrderNumber] = useState("");
  const [orderDateTime, setOrderDateTime] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");

  const cashReceivedAmount = Number(cashReceived) || 0;
  const canConfirmCash =
    cashReceived.trim() !== "" &&
    Number.isFinite(cashReceivedAmount) &&
    cashReceivedAmount >= total;

  const handleClose = useCallback(
    () => onClose(checkoutStatus === "complete"),
    [checkoutStatus, onClose]
  );

  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === "Escape" && !submitting) handleClose();
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [handleClose, submitting]);

  const confirmPayment = async () => {
    if (!branchId) {
      setSubmitError("Vui lòng chọn chi nhánh bán hàng trước khi thanh toán.");
      return;
    }

    setSubmitting(true);
    setSubmitError("");

    try {
      const apiMethod = paymentMethod === "cash" ? "CASH" : "QR_TRANSFER";
      const response = await orderApi.checkoutPos({
        branchId,
        customerName: selectedCustomer?.name || "Walk-in Customer",
        customerPhone: selectedCustomer?.phone || null,
        paymentMethod: apiMethod,
        discount,
        items: items.map((item) => ({
          skuId: item.id,
          quantity: item.quantity,
        })),
      });

      const created = response?.data ?? response;
      const completedAt = created?.createdAt || new Date().toISOString();
      const completedOrderNumber =
        created?.orderCode || created?.id || `POS-${Date.now()}`;

      onPaymentComplete({
        id: completedOrderNumber,
        createdAt: completedAt,
        customer: {
          name: selectedCustomer?.name || "Walk-in Customer",
          phone: selectedCustomer?.phone || "",
        },
        items: items.map(({ id, name, sku, price, quantity }) => ({
          id,
          name,
          sku,
          price,
          quantity,
        })),
        subtotal,
        vat,
        discount,
        total: Number(created?.totalAmount ?? total),
        paymentMethod,
      });

      setOrderNumber(completedOrderNumber);
      setOrderDateTime(completedAt);
      setCheckoutStatus("complete");
    } catch (err) {
      const msg =
        err?.response?.data?.message ||
        err?.response?.data?.error ||
        err?.message ||
        "Thanh toán thất bại.";
      setSubmitError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="pos-checkout-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !submitting) handleClose();
      }}
    >
      <section
        className="pos-checkout-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="pos-checkout-title"
      >
        {checkoutStatus === "payment" ? (
          <>
            <header className="pos-checkout-header">
              <div>
                <h2 id="pos-checkout-title">Thanh toán</h2>
                <p>Chọn phương thức thanh toán cho đơn hàng</p>
              </div>
              <button
                type="button"
                className="pos-checkout-close"
                onClick={handleClose}
                disabled={submitting}
                aria-label="Đóng cửa sổ thanh toán"
              >
                ×
              </button>
            </header>

            <div className="pos-checkout-total">
              <span>Khách cần thanh toán</span>
              <strong>{formatMoney(total)}</strong>
            </div>

            <fieldset className="pos-payment-methods">
              <legend>Phương thức thanh toán</legend>
              <button
                type="button"
                className={`pos-payment-method ${
                  paymentMethod === "cash" ? "active" : ""
                }`}
                onClick={() => setPaymentMethod("cash")}
                aria-pressed={paymentMethod === "cash"}
              >
                <span className="pos-payment-icon cash" aria-hidden="true">
                  ₫
                </span>
                <strong>Tiền mặt</strong>
                <small>Nhận tiền tại quầy</small>
              </button>
              <button
                type="button"
                className={`pos-payment-method ${
                  paymentMethod === "qr" ? "active" : ""
                }`}
                onClick={() => setPaymentMethod("qr")}
                aria-pressed={paymentMethod === "qr"}
              >
                <span className="pos-payment-icon qr" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none">
                    <path d="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 14h2v6h-2zM14 18h2v2h-2z" />
                  </svg>
                </span>
                <strong>QR / Chuyển khoản</strong>
                <small>Quét mã thanh toán</small>
              </button>
            </fieldset>

            <div className="pos-payment-details">
              {paymentMethod === "cash" && (
                <>
                  <label htmlFor="pos-cash-received">Tiền khách đưa</label>
                  <div className="pos-cash-input-wrap">
                    <input
                      id="pos-cash-received"
                      type="number"
                      min="0"
                      step="1000"
                      value={cashReceived}
                      onChange={(event) => setCashReceived(event.target.value)}
                    />
                    <span>đ</span>
                  </div>
                  <div
                    className="pos-cash-quick-amounts"
                    aria-label="Số tiền gợi ý"
                  >
                    {[
                      { label: "100k", amount: 100000 },
                      { label: "200k", amount: 200000 },
                      { label: "500k", amount: 500000 },
                      { label: "Đủ tiền", amount: total },
                    ].map(({ label, amount }) => (
                      <button
                        type="button"
                        key={label}
                        onClick={() => setCashReceived(String(amount))}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                  <div className="pos-cash-change">
                    <span>Tiền thừa</span>
                    <strong>
                      {formatMoney(Math.max(0, cashReceivedAmount - total))}
                    </strong>
                  </div>
                  {cashReceivedAmount < total && (
                    <p className="pos-payment-hint error" role="alert">
                      Số tiền khách đưa chưa đủ.
                    </p>
                  )}
                </>
              )}
              {paymentMethod === "qr" && (
                <div className="pos-payment-placeholder">
                  <div>
                    <strong>Thanh toán chuyển khoản / QR</strong>
                    <p>Xác nhận khi khách đã chuyển khoản đủ {formatMoney(total)}.</p>
                  </div>
                </div>
              )}
              {submitError && (
                <p className="pos-payment-hint error" role="alert" style={{ marginTop: 10 }}>
                  {submitError}
                </p>
              )}
            </div>

            <footer className="pos-checkout-actions">
              <button
                type="button"
                className="pos-checkout-cancel"
                onClick={handleClose}
                disabled={submitting}
              >
                Quay lại
              </button>
              <button
                type="button"
                className="pos-checkout-confirm"
                disabled={submitting || (paymentMethod === "cash" && !canConfirmCash)}
                onClick={confirmPayment}
              >
                {submitting ? "Đang xử lý..." : "Xác nhận thanh toán"}
              </button>
            </footer>
          </>
        ) : (
          <>
            <header className="pos-checkout-success">
              <span aria-hidden="true">✓</span>
              <h2 id="pos-checkout-title">Thanh toán thành công</h2>
              <p>Đơn hàng đã được trừ tồn kho và ghi nhận vào hệ thống.</p>
            </header>
            <div className="pos-receipt">
              <div className="pos-receipt-brand">
                <strong>{shopInfo.name || "OISM POS"}</strong>
                <span>HÓA ĐƠN BÁN HÀNG</span>
              </div>
              <div className="pos-receipt-meta">
                <span>Mã đơn</span>
                <strong>{orderNumber}</strong>
                <span>Ngày giờ</span>
                <strong>
                  <time dateTime={orderDateTime}>
                    {formatReceiptDateTime(orderDateTime)}
                  </time>
                </strong>
                <span>Khách hàng</span>
                <strong>{selectedCustomer.name}</strong>
              </div>
              <div className="pos-receipt-items">
                {items.map((item) => (
                  <div key={item.id}>
                    <span>
                      {item.name} × {item.quantity}
                    </span>
                    <strong>{formatMoney(item.price * item.quantity)}</strong>
                  </div>
                ))}
              </div>
              <div className="pos-receipt-totals">
                <div>
                  <span>Tạm tính</span>
                  <span>{formatMoney(subtotal)}</span>
                </div>
                {discount > 0 && (
                  <div>
                    <span>Giảm giá</span>
                    <span>−{formatMoney(discount)}</span>
                  </div>
                )}
                <div className="pos-receipt-grand-total">
                  <strong>Tổng cộng</strong>
                  <strong>{formatMoney(total)}</strong>
                </div>
              </div>
              <p className="pos-receipt-payment">
                Thanh toán: {paymentMethod === "cash" ? "Tiền mặt" : "QR / Chuyển khoản"}
              </p>
              <p className="pos-receipt-thanks">Cảm ơn quý khách!</p>
            </div>
            <footer className="pos-checkout-actions">
              <button
                type="button"
                className="pos-checkout-cancel"
                onClick={handleClose}
              >
                Đóng
              </button>
              <button
                type="button"
                className="pos-checkout-confirm"
                onClick={() => window.print()}
              >
                In hóa đơn
              </button>
            </footer>
          </>
        )}
      </section>
    </div>
  );
}

export default CartCheckoutModal;