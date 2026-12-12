import { useState } from "react";
import "./App.css";

function Login({ onNavigate }) {
  const [form, setForm] = useState({
    username: "",
    password: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [loading, setLoading] = useState(false);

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
    setSuccess(false);

    if (!form.username.trim() || !form.password) {
      setMessage("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
      return;
    }

    const API_URL = "http://localhost:8080/api/auth/login";
    setLoading(true);

    try {
      const res = await fetch(API_URL, {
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
        setSuccess(false);
        setMessage(errMsg);
        return;
      }

      // Lưu thông tin phiên đăng nhập cơ bản cho các trang quản trị (Payment / Thống kê)
      if (typeof data === "object" && data !== null) {
        localStorage.setItem("bluemoon_user", JSON.stringify(data));
      }

      setSuccess(true);
      setMessage(
        typeof data === "object" && data?.message
          ? data.message
          : "Đăng nhập thành công!"
      );
    } catch (err) {
      setSuccess(false);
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

          <form onSubmit={handleSubmit}>
            <div className="input-group">
              <label>Tên đăng nhập</label>
              <input
                name="username"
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
              <div className={success ? "message success" : "message error"}>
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