import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { authApi } from "@/infrastructure/api/authApi";
import "@/presentation/styles/Register.css";

const Register = () => {
  const navigate = useNavigate();

  const [formData, setFormData] = useState({
    username: "",
    email: "",
    fullName: "",
    phone: "",
    storeName: "",
    role: "OWNER",
    password: "",
    repeatPassword: "",
  });

  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleRegister = async (e) => {
    e.preventDefault();

    const tenantCode = formData.username.trim();
    if (!/^[A-Za-z0-9][A-Za-z0-9-]{2,49}$/.test(tenantCode)) {
      alert("Mã cửa hàng (Tenant Code) chỉ gồm chữ không dấu, số, dấu gạch ngang (-) và dài 3–50 ký tự!");
      return;
    }

    if (formData.password.length < 8) {
      alert("Mật khẩu phải có ít nhất 8 ký tự!");
      return;
    }

    if (formData.password !== formData.repeatPassword) {
      alert("Mật khẩu nhập lại không khớp!");
      return;
    }

    setLoading(true);
    try {
      await authApi.register({
        tenantCode,
        email: formData.email.trim(),
        fullName: formData.fullName.trim(),
        phone: formData.phone.trim(),
        storeName: formData.storeName.trim() || tenantCode,
        role: formData.role,
        password: formData.password,
      });

      alert("Đăng ký cửa hàng thành công! Vui lòng đăng nhập.");
      navigate("/login");
    } catch (err) {
      const errorMsg =
        err?.response?.data?.error ||
        err?.response?.data?.message ||
        err?.message ||
        "Đăng ký thất bại. Mã cửa hàng hoặc Email có thể đã tồn tại!";
      alert(errorMsg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="register-container">
      <div className="register-card">
        <h1>REGISTER OISM</h1>
        <form onSubmit={handleRegister}>
          <div className="form-grid">
            <div className="form-group">
              <label>Mã cửa hàng (Tenant Code) *</label>
              <input
                name="username"
                placeholder="VD: alpha-store (chữ không dấu, số, dấu -)"
                value={formData.username}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Email *</label>
              <input
                type="email"
                name="email"
                placeholder="example@oism.vn"
                value={formData.email}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Họ và tên chủ cửa hàng *</label>
              <input
                name="fullName"
                placeholder="Nguyễn Văn A"
                value={formData.fullName}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Số điện thoại *</label>
              <input
                name="phone"
                placeholder="090xxxxxxx"
                value={formData.phone}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Tên cửa hàng hiển thị *</label>
              <input
                name="storeName"
                placeholder="Alpha Store"
                value={formData.storeName}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Vai trò tài khoản (Role)</label>
              <select
                name="role"
                className="form-select"
                value={formData.role}
                onChange={handleChange}
              >
                <option value="OWNER">Chủ cửa hàng (OWNER)</option>
              </select>
            </div>

            <div className="form-group">
              <label>Mật khẩu (tối thiểu 8 ký tự) *</label>
              <input
                type="password"
                name="password"
                placeholder="Tối thiểu 8 ký tự"
                value={formData.password}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-group">
              <label>Nhập lại mật khẩu *</label>
              <input
                type="password"
                name="repeatPassword"
                placeholder="Nhập lại mật khẩu"
                value={formData.repeatPassword}
                onChange={handleChange}
                required
              />
            </div>
          </div>

          <button type="submit" className="btn-register" disabled={loading}>
            {loading ? "Processing..." : "Register"}
          </button>

          <div className="back-to-login">
            <Link to="/login" className="login-link">
              Already have an account? Login
            </Link>
          </div>
        </form>
      </div>
    </div>
  );
};

export default Register;