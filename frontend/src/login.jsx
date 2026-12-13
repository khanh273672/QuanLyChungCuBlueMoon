import { useState } from "react";
import { requestWithCsrf } from "./session.js";
import { accountPage, apartmentsPage, campaignPage, feeTypePage, mandatoryFeePage, monthlyBillingPage, reportPage, residenceChangesPage, residentFeesPage, residentLinksPage, residentsPage, vehiclesPage } from "./adminRoutes.js";
import "./app.css";

function Login({ onNavigate }) {
  const [form, setForm] = useState({
    username: "",
    password: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const loginParams = new URLSearchParams(window.location.search);

  const goTo = (path) => {
    window.history.pushState({}, "", path);
    window.dispatchEvent(new PopStateEvent("popstate"));
    if (onNavigate) onNavigate(path);
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setMessage("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage("");

    if (!form.username.trim() || !form.password) {
      setMessage("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
      return;
    }

    const API_URL = "/api/auth/login";
    setLoading(true);

    try {
      const res = await requestWithCsrf(API_URL, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          username: form.username.trim(),
          password: form.password,
        }),
      });

      const contentType = res.headers.get("content-type") || "";
      const data = contentType.includes("application/json")
        ? await res.json()
        : await res.text();

      if (!res.ok) {
        const errMsg =
          typeof data === "string"
            ? data || `Đăng nhập thất bại (mã ${res.status}).`
            : data.message ||
              data.error ||
              `Đăng nhập thất bại (mã ${res.status}).`;
        setMessage(errMsg);
        return;
      }

      const next = loginParams.get("next");
      if (data?.role === "ADMIN") {
        const adminPages = [feeTypePage, mandatoryFeePage, reportPage, residentLinksPage, apartmentsPage, residentsPage,
          residenceChangesPage, vehiclesPage, monthlyBillingPage, accountPage];
        window.location.replace(adminPages.includes(next) ? next : campaignPage);
        return;
      }
      if (data?.role === "RESIDENT") {
        window.location.replace(next === accountPage ? accountPage : residentFeesPage);
        return;
      }
      setMessage("Tài khoản chưa được cấp vai trò sử dụng.");
    } catch (err) {
      setMessage(
        "Không thể kết nối tới Backend (kiểm tra server :8080, CORS hoặc mạng)."
      );
      console.error("Lỗi khi gọi API đăng nhập:", err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="page">
      <div className="register-container">
        <div className="brand-section">
          <div className="logo">BM</div>
          <h1>BlueMoon</h1>
          <p>HỆ THỐNG QUẢN LÝ CHUNG CƯ</p>

          <div className="brand-description">
            <h2>Quản lý thông minh</h2>
            <p>
              Nền tảng hỗ trợ Ban quản trị quản lý căn hộ, cư dân và các khoản
              thu phí tại chung cư BlueMoon.
            </p>
          </div>

          <div className="building-icon">⌂</div>
        </div>

        <div className="form-section">
          <div className="form-header">
            <span className="subtitle">BLUEMOON MANAGEMENT SYSTEM</span>
            <h2>Đăng nhập</h2>
            <p>Nhập thông tin tài khoản để truy cập hệ thống.</p>
          </div>
          {loginParams.get("passwordChanged") === "1" && (
            <div className="message success" role="status">Đã đổi mật khẩu. Hãy đăng nhập bằng mật khẩu mới.</div>
          )}

          <form onSubmit={handleSubmit}>
            <div className="input-group">
              <label>Tên đăng nhập</label>
              <input
                name="username"
                autoComplete="username"
                value={form.username}
                onChange={handleChange}
                placeholder="Nhập tên đăng nhập"
              />
            </div>

            <div className="input-group">
              <label>Mật khẩu</label>
              <div className="password-wrapper">
                <input
                  type={showPassword ? "text" : "password"}
                  name="password"
                  autoComplete="current-password"
                  value={form.password}
                  onChange={handleChange}
                  placeholder="Nhập mật khẩu"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? "Ẩn" : "Hiện"}
                </button>
              </div>
            </div>

            {message && (
              <div className="message error" role="alert">
                {message}
              </div>
            )}

            <button type="submit" className="submit-btn" disabled={loading}>
              {loading ? "ĐANG ĐĂNG NHẬP..." : "ĐĂNG NHẬP"}
            </button>
          </form>

          {/* Chuyển nhanh sang Sign up ở ngay bên dưới */}
          <div className="form-footer">
            <p>
              Chưa có tài khoản?{" "}
              <a
                href="/register"
                onClick={(e) => {
                  e.preventDefault();
                  goTo("/register");
                }}
              >
                Đăng ký ngay
              </a>
            </p>
            <span>© 2026 BlueMoon Management System</span>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Login;
