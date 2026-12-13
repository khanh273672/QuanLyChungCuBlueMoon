import { useEffect, useState } from "react";
import Login from "./login.jsx";
import { requestWithCsrf } from "./session.js";
import "./app.css";

const normalizePath = (p) => {
  if (!p || p === "/") return "/login";
  return p;
};

function App() {
  const [path, setPath] = useState(() => normalizePath(window.location.pathname));

  const [form, setForm] = useState({
    fullName: "",
    email: "",
    phone: "",
    username: "",
    password: "",
    confirmPassword: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const onPopState = () => {
      setPath(normalizePath(window.location.pathname));
    };
    window.addEventListener("popstate", onPopState);
    return () => window.removeEventListener("popstate", onPopState);
  }, []);

  const navigateTo = (nextPath) => {
    const target = normalizePath(nextPath);
    window.history.pushState({}, "", target);
    setPath(target);
    setMessage("");
    setSuccess(false);
  };

  if (path === "/login") {
    return <Login onNavigate={navigateTo} />;
  }

  const handleChange = (e) => {
    const { name, value } = e.target;

    setForm((prev) => ({
      ...prev,
      [name]: value,
    }));

    setMessage("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage("");
    setSuccess(false);

    if (Object.values(form).some((value) => !value.trim())) {
      setMessage("Vui lòng nhập đầy đủ thông tin.");
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(form.email)) {
      setMessage("Email không hợp lệ.");
      return;
    }

    const phoneRegex = /^0\d{9}$/;
    if (!phoneRegex.test(form.phone)) {
      setMessage("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0.");
      return;
    }

    if (form.username.length < 4) {
      setMessage("Tên đăng nhập phải có ít nhất 4 ký tự.");
      return;
    }

    if (form.password.length < 8) {
      setMessage("Mật khẩu phải có ít nhất 8 ký tự.");
      return;
    }

    if (form.password !== form.confirmPassword) {
      setMessage("Mật khẩu xác nhận không khớp.");
      return;
    }

    const API_URL = "/api/auth/register";

    setLoading(true);
    try {
      const res = await requestWithCsrf(API_URL, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          phone: form.phone.trim(),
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
            ? data || `Đăng ký thất bại (mã ${res.status}).`
            : data.message ||
              data.error ||
              `Đăng ký thất bại (mã ${res.status}).`;
        setSuccess(false);
        setMessage(errMsg);
        return;
      }

      setSuccess(true);
      setMessage(
        typeof data === "string"
          ? data || "Đăng ký tài khoản thành công!"
          : data.message || "Đăng ký tài khoản thành công!"
      );

      setForm({
        fullName: "",
        email: "",
        phone: "",
        username: "",
        password: "",
        confirmPassword: "",
      });
    } catch (err) {
      setSuccess(false);
      setMessage(
        "Không thể kết nối tới Backend (kiểm tra server :8080, CORS hoặc mạng)."
      );
      console.error("Lỗi khi gọi API đăng ký:", err);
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
            <h2>Tạo tài khoản</h2>
            <p>Nhập thông tin để đăng ký tài khoản hệ thống.</p>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="input-group">
              <label>Họ và tên</label>
              <input
                name="fullName"
                value={form.fullName}
                onChange={handleChange}
                placeholder="Nhập họ và tên"
              />
            </div>

            <div className="input-group">
              <label>Email</label>
              <input
                type="email"
                name="email"
                value={form.email}
                onChange={handleChange}
                placeholder="example@gmail.com"
              />
            </div>

            <div className="input-group">
              <label>Số điện thoại</label>
              <input
                name="phone"
                value={form.phone}
                onChange={handleChange}
                placeholder="Nhập số điện thoại"
                maxLength={10}
              />
            </div>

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
                  placeholder="Ít nhất 8 ký tự"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? "Ẩn" : "Hiện"}
                </button>
              </div>
            </div>

            <div className="input-group">
              <label>Xác nhận mật khẩu</label>
              <div className="password-wrapper">
                <input
                  type={showConfirmPassword ? "text" : "password"}
                  name="confirmPassword"
                  value={form.confirmPassword}
                  onChange={handleChange}
                  placeholder="Nhập lại mật khẩu"
                />
                <button
                  type="button"
                  onClick={() =>
                    setShowConfirmPassword(!showConfirmPassword)
                  }
                >
                  {showConfirmPassword ? "Ẩn" : "Hiện"}
                </button>
              </div>
            </div>

            {message && (
              <div className={success ? "message success" : "message error"}>
                {message}
              </div>
            )}

            <button type="submit" className="submit-btn" disabled={loading}>
              {loading ? "ĐANG ĐĂNG KÝ..." : "ĐĂNG KÝ TÀI KHOẢN"}
            </button>
          </form>

          <div className="form-footer">
            <p>
              Đã có tài khoản?{" "}
              <a
                href="/login"
                onClick={(e) => {
                  e.preventDefault();
                  navigateTo("/login");
                }}
              >
                Đăng nhập
              </a>
            </p>
            <p><a href="/admin/contribution-reports">Thống kê đóng góp</a></p>
            <span>© 2026 BlueMoon Management System</span>
          </div>
        </div>
      </div>
    </div>
  );
}

export default App;
