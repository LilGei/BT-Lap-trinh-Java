import axiosClient from "@/infrastructure/http/axiosClient";

const reportApi = {
  getRevenue: (params = {}) =>
    axiosClient.get("/reports/gross-profit", { params }),
  getGrossProfit: (params = {}) =>
    axiosClient.get("/reports/gross-profit", { params }),
  getLowStock: (params = {}) =>
    axiosClient.get("/reports/low-stock", { params }),
};

export default reportApi;