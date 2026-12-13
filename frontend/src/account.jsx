import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import ResidentHeader from './ResidentHeader.jsx';
import Feedback from './Feedback.jsx';
import { accountPage, loginFor } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/account';

function ProfileForm({ profile, setProfile }) {
  const [email, setEmail] = useState(profile.email);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const updatingEmail = email.trim() !== profile.email;

  async function save(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const body = { fullName: fields.get('fullName').trim(), email: email.trim(), phone: fields.get('phone').trim() };
    if (updatingEmail) body.currentPassword = fields.get('currentPassword');
    setBusy(true);
    setNotice(null);
    try {
      const updated = await campaignRequest(endpoint, { method: 'PUT', body });
      setProfile(updated);
      setEmail(updated.email);
      setNotice({ message: 'Đã lưu thông tin cá nhân.' });
    } catch (error) {
      setNotice({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className={styles.card} aria-labelledby="profile-heading">
      <h2 id="profile-heading">Thông tin cá nhân</h2>
      <form className={styles.form} aria-labelledby="profile-heading" onSubmit={save}>
        <label>Tên đăng nhập <input value={profile.username} readOnly autoComplete="username" /></label>
        <label>Họ và tên <input name="fullName" autoComplete="name" required maxLength={150} defaultValue={profile.fullName} /></label>
        <label>Email <input name="email" type="email" autoComplete="email" required maxLength={254}
          value={email} onChange={event => setEmail(event.target.value)} /></label>
        <label>Số điện thoại <input name="phone" type="tel" autoComplete="tel" required maxLength={32} defaultValue={profile.phone} /></label>
        {updatingEmail && (
          <label>
            Mật khẩu hiện tại để đổi email
            <input name="currentPassword" type="password" autoComplete="current-password" required maxLength={256} />
          </label>
        )}
        <Feedback notice={notice} />
        <button type="submit" className={styles.primary} disabled={busy}>Lưu thông tin</button>
      </form>
    </section>
  );
}

function PasswordForm() {
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  async function save(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const currentPassword = fields.get('currentPassword');
    const newPassword = fields.get('newPassword');
    if (newPassword !== fields.get('confirmation')) {
      setNotice({ error: true, message: 'Hai lần nhập mật khẩu mới chưa khớp.' });
      return;
    }
    setNotice(null);
    setBusy(true);
    try {
      await campaignRequest(`${endpoint}/password`, { method: 'PUT', body: { currentPassword, newPassword } });
      window.location.replace(`${loginFor(accountPage)}&passwordChanged=1`);
    } catch (error) {
      setNotice({ error: true, message: error.message });
      setBusy(false);
    }
  }

  return (
    <section className={styles.card} aria-labelledby="password-heading">
      <h2 id="password-heading">Đổi mật khẩu</h2>
      <form className={styles.form} aria-labelledby="password-heading" onSubmit={save}>
        <label>Mật khẩu hiện tại <input name="currentPassword" type="password" autoComplete="current-password" maxLength={256} required /></label>
        <label>
          Mật khẩu mới
          <input name="newPassword" type="password" autoComplete="new-password" minLength={8} maxLength={72} required />
          <span className={styles.hint}>Từ 8 ký tự trở lên.</span>
        </label>
        <label>Xác nhận mật khẩu mới <input name="confirmation" type="password" autoComplete="new-password" minLength={8} maxLength={72} required /></label>
        <p className={styles.hint}>Bạn sẽ cần đăng nhập lại sau khi đổi mật khẩu.</p>
        <Feedback notice={notice} />
        <button type="submit" className={styles.primary} disabled={busy}>Đổi mật khẩu</button>
      </form>
    </section>
  );
}

export default function AccountPage() {
  const [profile, setProfile] = useState(null);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    const request = new AbortController();
    campaignRequest(endpoint, { signal: request.signal }).then(data => {
      if (!request.signal.aborted) setProfile(data);
    }).catch(error => {
      if (!request.signal.aborted) setLoadError(error.message);
    });
    return () => request.abort();
  }, []);

  const Header = profile?.role === 'ADMIN' ? AdminHeader : ResidentHeader;
  return (
    <main className={layout.page}>
      {profile ? (
        <>
          <Header title="Tài khoản" current={accountPage} />
          <div className={styles.columns}>
            <ProfileForm profile={profile} setProfile={setProfile} />
            <PasswordForm />
          </div>
        </>
      ) : (
        <>
          <header className={styles.header}><h1>Tài khoản</h1></header>
          {loadError ? <Feedback notice={{ error: true, message: loadError }} />
            : <p className={styles.muted} role="status">Đang tải thông tin tài khoản…</p>}
        </>
      )}
    </main>
  );
}
