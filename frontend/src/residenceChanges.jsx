import { useEffect, useRef, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { residenceChangesPage, residentsPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import { DirectoryTable } from './directory.jsx';
import { reportDateLabel } from './reportPresentation.jsx';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const changesApi = '/api/admin/residence-changes';
const changeTypes = {
  TEMPORARY_STAY: 'Tạm trú',
  TEMPORARY_ABSENCE: 'Tạm vắng',
  MOVE_IN: 'Chuyển đến',
  MOVE_OUT: 'Chuyển đi',
};
const residentLabel = resident => `${resident.fullName} · ${resident.apartmentCode}`;

const columns = [
  ['Cư dân', row => row.residentName],
  ['Căn hộ hiện tại', row => row.currentApartmentCode],
  ['Loại biến động', row => changeTypes[row.changeType]],
  ['Ngày bắt đầu', row => reportDateLabel(row.startDate)],
  ['Ngày kết thúc', row => row.endDate ? reportDateLabel(row.endDate) : '—'],
  ['Lý do', row => row.reason],
  ['Người ghi nhận', row => row.approvedByName ?? '—'],
];

function ChangeEditor({ record, residents, busy, error, onSave, onClose }) {
  const heading = useRef(null);

  useEffect(() => {
    heading.current?.focus();
  }, []);

  function submit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    onSave({
      residentId: Number(fields.get('residentId')),
      changeType: fields.get('changeType'),
      startDate: fields.get('startDate'),
      endDate: fields.get('endDate') || null,
      reason: fields.get('reason').trim(),
    });
  }

  return (
    <section className={`${styles.card} ${styles.narrowCard}`} aria-labelledby="residence-editor">
      <h2 id="residence-editor" ref={heading} tabIndex={-1}>
        {record.id ? 'Sửa biến động cư trú' : 'Thêm biến động cư trú'}
      </h2>
      <p className={styles.muted}>Cập nhật căn hộ và tình trạng hiện tại trong hồ sơ cư dân.</p>
      <form className={styles.form} onSubmit={submit} aria-labelledby="residence-editor">
        <label>Cư dân
          <select name="residentId" defaultValue={record.residentId} required>
            <option value="">Chọn cư dân</option>
            {residents.map(resident => (
              <option key={resident.id} value={resident.id}>{residentLabel(resident)}</option>
            ))}
          </select>
        </label>
        <label>Loại biến động
          <select name="changeType" defaultValue={record.changeType ?? ''} required>
            <option value="">Chọn loại biến động</option>
            {Object.entries(changeTypes).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <div className={styles.fields}>
          <label>Ngày bắt đầu <input name="startDate" type="date" min="1000-01-01" max="9999-12-31"
            defaultValue={record.startDate} required /></label>
          <label>Ngày kết thúc <input name="endDate" type="date" min="1000-01-01" max="9999-12-31"
            defaultValue={record.endDate ?? ''} /></label>
        </div>
        <label>Lý do <textarea name="reason" maxLength={500} defaultValue={record.reason} required /></label>
        <Feedback notice={error} />
        <div className={styles.formActions}>
          <button className={styles.primary} type="submit" disabled={busy}>Lưu biến động</button>
          <button className={styles.secondary} type="button" onClick={onClose} disabled={busy}>Quay lại</button>
        </div>
      </form>
    </section>
  );
}

export default function ResidenceChangesPage() {
  const [data, setData] = useState(null);
  const [residentId, setResidentId] = useState(() =>
    new URLSearchParams(window.location.search).get('residentId') ?? '');
  const [changeType, setChangeType] = useState('');
  const [editor, setEditor] = useState(null);
  const [version, setVersion] = useState(0);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const [formError, setFormError] = useState(null);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([campaignRequest(changesApi, options), campaignRequest('/api/admin/residents', options)])
      .then(([changes, residents]) => {
        if (controller.signal.aborted) return;
        setData({ changes, residents });
        setLoadError('');
        setResidentId(current => residents.some(resident => String(resident.id) === current) ? current : '');
      })
      .catch(error => {
        if (!controller.signal.aborted) setLoadError(error.message);
      });
    return () => controller.abort();
  }, [version]);

  function openEditor(record) {
    setEditor(record);
    setFormError(null);
    setNotice(null);
  }

  async function save(body) {
    if (!body.reason) {
      setFormError({ error: true, message: 'Vui lòng nhập lý do.' });
      return;
    }
    setBusy(true);
    setFormError(null);
    try {
      const result = await campaignRequest(editor.id ? `${changesApi}/${editor.id}` : changesApi,
        { method: editor.id ? 'PUT' : 'POST', body });
      setEditor(null);
      setResidentId(String(body.residentId));
      setChangeType('');
      setNotice(result);
      setVersion(current => current + 1);
    } catch (error) {
      setFormError({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  const rows = data?.changes.filter(change => (
    (!residentId || String(change.residentId) === residentId) && (!changeType || change.changeType === changeType)
  ));

  return (
    <main className={layout.page}>
      <AdminHeader title="Lịch sử cư trú" current={residenceChangesPage} />
      <div className={styles.workspace}>
        {editor && <ChangeEditor key={editor.id ?? 'new'} record={editor} residents={data.residents}
          busy={busy} error={formError} onSave={save} onClose={() => setEditor(null)} />}
        <section className={styles.card} aria-labelledby="residence-history">
          <div className={styles.cardHeading}>
            <h2 id="residence-history">Biến động cư trú</h2>
            <div className={styles.formActions}>
              <a className={styles.textLink} href={residentsPage}>Hồ sơ cư dân</a>
              <button className={styles.secondary} type="button" disabled={busy || !data?.residents.length}
                onClick={() => openEditor({ residentId, changeType })}>Thêm biến động</button>
              <button className={styles.secondary} type="button" disabled={busy}
                onClick={() => setVersion(current => current + 1)}>Làm mới</button>
            </div>
          </div>
          <Feedback notice={notice} />
          {loadError && <Feedback notice={{ error: true, message: loadError }} />}
          {data ? (
            <>
              <div className={`${styles.fields} ${styles.historyFilters}`}>
                <label className={styles.campaignSelect}>Lọc theo cư dân
                  <select value={residentId} onChange={event => setResidentId(event.target.value)}>
                    <option value="">Tất cả cư dân</option>
                    {data.residents.map(resident => (
                      <option key={resident.id} value={resident.id}>{residentLabel(resident)}</option>
                    ))}
                  </select>
                </label>
                <label className={styles.campaignSelect}>Lọc theo loại biến động
                  <select value={changeType} onChange={event => setChangeType(event.target.value)}>
                    <option value="">Tất cả loại</option>
                    {Object.entries(changeTypes).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                  </select>
                </label>
              </div>
              <div className={styles.historyTable}>
                <DirectoryTable rows={rows} columns={columns} onEdit={openEditor} busy={busy} />
              </div>
            </>
          ) : !loadError && <p className={styles.muted} role="status">Đang tải lịch sử cư trú…</p>}
        </section>
      </div>
    </main>
  );
}
