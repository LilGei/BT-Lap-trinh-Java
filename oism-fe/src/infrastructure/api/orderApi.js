import axiosClient from "@/infrastructure/http/axiosClient";

export const orderApi = {
  getOrders: (params = {}) => axiosClient.get("/orders", { params }),
  getOrderById: (id) => axiosClient.get(`/orders/${id}`),
  createOrder: (data) => axiosClient.post("/orders", data),
  updateStatus: (id, status) =>
    axiosClient.patch(`/orders/${id}/status`, { status }),

  // Thanh toán POS tại quầy
  checkoutPos: (data) => axiosClient.post("/pos/checkout", data),

  // Giả lập Webhook đơn hàng từ Shopee / TikTok / Lazada
  simulateWebhook: (channelOrPayload, payload) => {
    if (typeof channelOrPayload === "string") {
      return axiosClient.post(
        `/webhooks/${channelOrPayload.toLowerCase()}/orders`,
        payload
      );
    }
    const channel = (channelOrPayload?.channel || "shopee").toLowerCase();
    return axiosClient.post(`/webhooks/${channel}/orders`, channelOrPayload);
  },
};

export default orderApi;