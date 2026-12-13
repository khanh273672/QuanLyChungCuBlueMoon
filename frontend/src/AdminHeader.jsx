import { useState } from 'react';
import { accountPage, apartmentsPage, campaignPage, feeTypePage, mandatoryFeePage, monthlyBillingPage, reportPage, residenceChangesPage, residentLinksPage, residentsPage, vehiclesPage } from './adminRoutes.js';
import { logout } from './session.js';
import styles from './campaigns.module.css';

export default function AdminHeader({ title, current }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function signOut() {
    setBusy(true);
    setError('');
    try {
      await logout();
      window.location.replace('/login');
    } catch {
      setError('Không thể đăng xuất. Vui lòng thử lại.');
      setBusy(false);
    }
  }

  return (
    <header className={styles.header}>
      <div className={styles.headerBar}>
        <a className={styles.brand} href={campaignPage}>BlueMoon</a>
        <nav className={styles.nav} aria-label="Quản trị chung cư">
          <a href={campaignPage} aria-current={current === campaignPage ? 'page' : undefined}>Đợt thu và thu phí</a>
          <a href={feeTypePage} aria-current={current === feeTypePage ? 'page' : undefined}>Loại phí</a>
          <a href={apartmentsPage} aria-current={current === apartmentsPage ? 'page' : undefined}>Căn hộ</a>
          <a href={residentsPage} aria-current={current === residentsPage ? 'page' : undefined}>Cư dân</a>
          <a href={residenceChangesPage} aria-current={current === residenceChangesPage ? 'page' : undefined}>Lịch sử cư trú</a>
          <a href={vehiclesPage} aria-current={current === vehiclesPage ? 'page' : undefined}>Xe đăng ký</a>
          <a href={monthlyBillingPage} aria-current={current === monthlyBillingPage ? 'page' : undefined}>Lập phí theo tháng</a>
          <a href={residentLinksPage} aria-current={current === residentLinksPage ? 'page' : undefined}>Liên kết cư dân</a>
          <a href={reportPage} aria-current={current === reportPage ? 'page' : undefined}>Thống kê đóng góp</a>
          <a href={mandatoryFeePage} aria-current={current === mandatoryFeePage ? 'page' : undefined}>Thống kê phí bắt buộc</a>
          <a href={accountPage} aria-current={current === accountPage ? 'page' : undefined}>Tài khoản</a>
        </nav>
        <button className={styles.secondary} type="button" onClick={signOut} disabled={busy}>Đăng xuất</button>
      </div>
      <h1>{title}</h1>
      {error && <p className={styles.alert} role="alert">{error}</p>}
    </header>
  );
}
