import axiosClient from "@/infrastructure/http/axiosClient";
import { tokenStorage } from "@/infrastructure/storage/tokenStorage";

const mapLoginPayload = (credentials) => ({
  identifier:
    credentials?.identifier ||
    credentials?.username ||
    credentials?.email ||
    credentials?.phone ||
    "",
  password: credentials?.password || "",
});

export const authApi = {
  // Đăng nhập User / Staff / Cashier
  login: (credentials) => {
    return axiosClient.post("/auth/login", mapLoginPayload(credentials));
  },

  // Đăng nhập Admin / Owner
  adminLogin: (credentials) => {
    return axiosClient.post("/auth/login", mapLoginPayload(credentials));
  },

  // Đăng ký cửa hàng (Tenant) + tài khoản Owner đầu tiên
  register: (userData) => {
    return axiosClient.post("/auth/register-tenant", {
      tenantCode: userData?.tenantCode || userData?.username,
      storeName: userData?.storeName || userData?.username,
      ownerName: userData?.ownerName || userData?.fullName,
      email: userData?.email,
      phone: userData?.phone,
      password: userData?.password,
    });
  },

  // Đăng xuất & thu hồi refresh token
  logout: (refreshToken) => {
    const rt = refreshToken || localStorage.getItem("refresh_token");
    if (!rt) return Promise.resolve();
    return axiosClient.post("/auth/logout", { refreshToken: rt });
  },

  // Lấy thông tin phiên hiện tại
  me: () => axiosClient.get("/auth/me"),

  // Quên mật khẩu / Đổi mật khẩu
  forgotPassword: (payload) => axiosClient.post("/auth/forgot-password", payload),
  changePassword: (payload) => axiosClient.post("/auth/change-password", payload),

  // Quản lý nhân viên & phân quyền (StaffPage)
  getStaffList: () => axiosClient.get("/users"),
  createStaff: (data) => axiosClient.post("/users", data),
  updateStaff: (id, data) => axiosClient.put(`/users/${id}`, data),
  toggleStaffStatus: (id) => axiosClient.patch(`/users/${id}/status`),
};

export default authApi;