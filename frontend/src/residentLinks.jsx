import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { residentLinksPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/admin/resident-links';

export default function ResidentLinksPage() {
  const [options, setOptions] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    const request = new AbortController();
    campaignRequest(endpoint, { signal: request.signal }).then(items => {
      if (!request.signal.aborted) setOptions(items);
    }).catch(error => {
      if (!request.signal.aborted) setLoadError(error.message);
    });
    return () => request.abort();
  }, []);

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const username = fields.get('username');
    const residentId = Number(fields.get('residentId'));
    setBusy(true);
    setNotice(null);
    try {
      const result = await campaignRequest(endpoint, { method: 'POST', body: { username, residentId } });
      setOptions(current => ({
        accounts: current.accounts.filter(account => account.username !== username),
        residents: current.residents.filter(resident => resident.id !== residentId),
      }));
      form.reset();
      setNotice({ message: result.message });
    } catch (error) {
      setNotice({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className={layout.page}>
      <AdminHeader title="Liên kết cư dân" current={residentLinksPage} />
      <section className={`${styles.card} ${styles.narrowCard}`}>
        <h2>Gắn tài khoản với hồ sơ căn hộ</h2>
        <p className={styles.muted}>Đối chiếu tên đăng nhập và hồ sơ cư dân trước khi cấp quyền xem phí của căn hộ.</p>
        {loadError ? <Feedback notice={{ message: loadError, error: true }} />
          : !options ? <p className={styles.muted} role="status">Đang tải hồ sơ…</p>
            : (
              <form className={styles.form} onSubmit={submit}>
                <label>
                  Tài khoản cư dân
                  <select name="username" required defaultValue="">
                    <option value="">Chọn tài khoản</option>
                    {options.accounts.map(account => (
                      <option key={account.username} value={account.username}>{account.fullName} · {account.username}</option>
                    ))}
                  </select>
                </label>
                <label>
                  Hồ sơ cư dân
                  <select name="residentId" required defaultValue="">
                    <option value="">Chọn hồ sơ và căn hộ</option>
                    {options.residents.map(resident => (
                      <option key={resident.id} value={resident.id}>{resident.apartmentCode} · {resident.fullName}</option>
                    ))}
                  </select>
                </label>
                <Feedback notice={notice} />
                <button type="submit" className={styles.primary}
                  disabled={busy || !options.accounts.length || !options.residents.length}>Liên kết tài khoản</button>
                {(!options.accounts.length || !options.residents.length) &&
                  <p className={styles.muted}>Cần có tài khoản đã đăng ký và hồ sơ cư dân chưa được liên kết.</p>}
              </form>
            )}
      </section>
    </main>
  );
}
