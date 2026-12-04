import axiosClient from "@/infrastructure/http/axiosClient";

const inventoryApi = {
  getBranches: () => axiosClient.get("/branches"),
  getBranchById: (id) => axiosClient.get(`/branches/${id}`),
  createBranch: (data) => axiosClient.post("/branches", data),
  updateBranch: (id, data) => axiosClient.put(`/branches/${id}`, data),
  toggleBranchActive: (id, value) =>
    axiosClient.patch(`/branches/${id}/active`, null, { params: { value } }),

  getSuppliers: () => axiosClient.get("/suppliers").catch(() => [{ id: "NCC-DEFAULT", name: "Nhà cung cấp mặc định" }]),
  createSupplier: (data) => axiosClient.post("/suppliers", data),
  updateSupplier: (id, data) => axiosClient.put(`/suppliers/${id}`, data),

  getVariants: (params = {}) => axiosClient.get("/variants/search", { params }),

  getPurchaseReceipts: (params = {}) =>
    axiosClient.get("/inventory/receipts", { params }),
  getPurchaseReceiptById: (id) =>
    axiosClient.get(`/inventory/receipts/${id}`),
  createPurchaseReceipt: (data) =>
    axiosClient.post("/inventory/receipts", data),
  confirmPurchaseReceipt: (id) =>
    axiosClient.post(`/inventory/receipts/${id}/confirm`),
  cancelPurchaseReceipt: (id) =>
    axiosClient.post(`/inventory/receipts/${id}/cancel`),

  getTransfers: () => axiosClient.get("/inventory/transfers"),
  getTransferById: (id) => axiosClient.get(`/inventory/transfers/${id}`),
  createTransfer: (data) => axiosClient.post("/inventory/transfers", data),
  dispatchTransfer: (id) => axiosClient.post(`/inventory/transfers/${id}/dispatch`),
  shipTransfer: (id) => axiosClient.post(`/inventory/transfers/${id}/dispatch`),
  receiveTransfer: (id) => axiosClient.post(`/inventory/transfers/${id}/receive`),
  cancelTransfer: (id) => axiosClient.post(`/inventory/transfers/${id}/cancel`),

  getStocktakes: () => axiosClient.get("/inventory/stocktakes"),
  getStocktakeById: (id) => axiosClient.get(`/inventory/stocktakes/${id}`),
  createStocktake: (data) => axiosClient.post("/inventory/stocktakes", data),
  saveStocktakeCounts: (id, counts) =>
    axiosClient.put(`/inventory/stocktakes/${id}/counts`, counts),
  completeStocktake: (id) =>
    axiosClient.post(`/inventory/stocktakes/${id}/complete`),
  deleteStocktake: (id) =>
    axiosClient.delete(`/inventory/stocktakes/${id}`),

  getInventoryStock: (params = {}) =>
    axiosClient.get("/inventory/stock", { params }),
  getInventoryLedger: (params = {}) =>
    axiosClient.get("/inventory/ledger", { params }),
  getLedger: (params = {}) =>
    axiosClient.get("/inventory/ledger", { params }),
  getLowStockAlerts: (params = {}) =>
    axiosClient.get("/reports/low-stock", { params }),
};

export default inventoryApi;