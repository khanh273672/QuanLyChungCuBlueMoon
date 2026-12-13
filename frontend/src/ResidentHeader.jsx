import { useState } from 'react';
import { accountPage, residentFeesPage } from './adminRoutes.js';
import Feedback from './Feedback.jsx';
import { logout } from './session.js';
import styles from './campaigns.module.css';

export default function ResidentHeader({ title, current }) {
  const [leaving, setLeaving] = useState(false);
  const [error, setError] = useState('');

  async function signOut() {
    setLeaving(true);
    setError('');
    try {
      await logout();
      window.location.replace('/login');
    } catch (error) {
      setError(error.message);
      setLeaving(false);
    }
  }

  return (
    <header className={styles.header}>
      <div className={styles.headerBar}>
        <a className={styles.brand} href={residentFeesPage}>BlueMoon</a>
        <nav className={styles.nav} aria-label="Cư dân chung cư">
          <a href={residentFeesPage} aria-current={current === residentFeesPage ? 'page' : undefined}>Phí căn hộ</a>
          <a href={accountPage} aria-current={current === accountPage ? 'page' : undefined}>Tài khoản</a>
        </nav>
        <button className={styles.secondary} type="button" disabled={leaving} onClick={signOut}>Đăng xuất</button>
      </div>
      {error && <Feedback notice={{ error: true, message: error }} />}
      <h1>{title}</h1>
    </header>
  );
}
