import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { residentLinksPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/admin/resident-links';

function LinkForm({ options, correction = false, onSave, busy, notice }) {
  const [accountName, setAccountName] = useState('');
  const records = correction ? options.linkedAccounts : options.accounts;
  const chosen = records.find(account => account.username === accountName);
  const headingId = correction ? 'correct-link-heading' : 'add-link-heading';

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const body = { username: accountName, residentId: Number(fields.get('residentId')) };
    if (correction) body.expectedResidentId = chosen.residentId;
    if (await onSave(body, correction)) {
      form.reset();
      setAccountName('');
    }
  }

  return (
    <section className={styles.card} aria-labelledby={headingId}>
      <h2 id={headingId}>{correction ? 'Sửa liên kết đã gán' : 'Gắn tài khoản với hồ sơ căn hộ'}</h2>
      <form className={styles.form} aria-labelledby={headingId} onSubmit={submit}>
        <label>
          Tài khoản cư dân
          <select name="username" required value={accountName} disabled={busy}
            onChange={event => setAccountName(event.target.value)}>
            <option value="">Chọn tài khoản</option>
            {records.map(account => (
              <option key={account.username} value={account.username}>{account.fullName} · {account.username}</option>
            ))}
          </select>
        </label>
        {correction && chosen && (
          <p className={styles.hint}>Đang liên kết với căn <strong>{chosen.apartmentCode}</strong> · {chosen.residentName}</p>
        )}
        <label>
          {correction ? 'Hồ sơ cư dân mới' : 'Hồ sơ cư dân'}
          <select name="residentId" key={accountName} required defaultValue="" disabled={busy}>
            <option value="">Chọn hồ sơ và căn hộ</option>
            {options.residents.map(resident => (
              <option key={resident.id} value={resident.id}>{resident.apartmentCode} · {resident.fullName}</option>
            ))}
          </select>
        </label>
        {correction && <p className={styles.hint}>Sau khi lưu, tài khoản sẽ xem các khoản phí của căn hộ mới.</p>}
        <Feedback notice={notice} />
        <button type="submit" className={styles.primary} disabled={busy || !chosen || !options.residents.length}>
          {correction ? 'Lưu liên kết mới' : 'Liên kết tài khoản'}
        </button>
        {!records.length && <p className={styles.muted}>{correction
          ? 'Chưa có tài khoản đang hoạt động đã liên kết.'
          : 'Chưa có tài khoản đang hoạt động cần liên kết.'}</p>}
        {!options.residents.length && <p className={styles.muted}>Cần có hồ sơ cư dân chưa được liên kết.</p>}
      </form>
    </section>
  );
}

export default function ResidentLinksPage() {
  const [options, setOptions] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [version, setVersion] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    campaignRequest(endpoint, { signal: request.signal }).then(items => {
      if (request.signal.aborted) return;
      setOptions(items);
      setLoadError('');
    }).catch(error => {
      if (!request.signal.aborted) setLoadError(error.message);
    });
    return () => request.abort();
  }, [version]);

  async function save(body, correction) {
    setBusy(true);
    setNotice(null);
    try {
      const result = await campaignRequest(endpoint, { method: correction ? 'PUT' : 'POST', body });
      setNotice({ correction, message: result.message });
      setVersion(current => current + 1);
      return true;
    } catch (error) {
      setNotice({ correction, error: true, message: error.message });
      return false;
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className={layout.page}>
      <AdminHeader title="Liên kết cư dân" current={residentLinksPage} />
      <div className={styles.workspace}>
        <div className={styles.formActions}>
          <button className={styles.secondary} type="button" disabled={busy}
            onClick={() => setVersion(current => current + 1)}>Làm mới danh sách</button>
        </div>
        {loadError && <Feedback notice={{ message: loadError, error: true }} />}
        {options ? (
          <div className={styles.columns}>
            <LinkForm options={options} busy={busy} onSave={save} notice={notice?.correction === false ? notice : null} />
            <LinkForm options={options} correction busy={busy} onSave={save} notice={notice?.correction ? notice : null} />
          </div>
        ) : !loadError && <p className={styles.muted} role="status">Đang tải hồ sơ…</p>}
      </div>
    </main>
  );
}
