import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { monthlyBillingPage, vehiclesPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import { DirectoryTable } from './directory.jsx';
import { reportDateLabel } from './reportPresentation.jsx';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/admin/vehicles';
const vehicleTypes = { MOTORBIKE: 'Xe máy', CAR: 'Ô tô' };
const columns = [
  ['Biển số', row => row.licensePlate],
  ['Căn hộ', row => row.apartmentCode],
  ['Loại xe', row => vehicleTypes[row.vehicleType]],
  ['Ngày đăng ký', row => reportDateLabel(row.registeredDate)],
  ['Ngày cuối gửi xe', row => row.unregisteredDate ? reportDateLabel(row.unregisteredDate) : 'Chưa đặt'],
];

export default function VehiclesPage() {
  const [data, setData] = useState(null);
  const [editor, setEditor] = useState(null);
  const [query, setQuery] = useState('');
  const [version, setVersion] = useState(0);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const [formError, setFormError] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([campaignRequest(endpoint, options), campaignRequest('/api/admin/apartments', options)])
      .then(([vehicles, apartments]) => {
        if (!controller.signal.aborted) setData({ vehicles, apartments });
      })
      .catch(error => {
        if (!controller.signal.aborted) setNotice({ error: true, message: error.message });
      });
    return () => controller.abort();
  }, [version]);

  function openEditor(record) {
    setEditor(record);
    setFormError(null);
  }

  async function save(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const endDate = { unregisteredDate: fields.get('unregisteredDate') || null };
    setBusy(true);
    setFormError(null);
    try {
      const result = await (editor.id
        ? campaignRequest(`${endpoint}/${editor.id}/end-date`, { method: 'PATCH', body: endDate })
        : campaignRequest(endpoint, { method: 'POST', body: {
          ...endDate, apartmentId: Number(fields.get('apartmentId')), licensePlate: fields.get('licensePlate').trim(),
          vehicleType: fields.get('vehicleType'), registeredDate: fields.get('registeredDate'),
        } }));
      setEditor(null);
      setVersion(current => current + 1);
      setNotice(result);
    } catch (error) {
      setFormError({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  const filter = query.trim().toLowerCase();
  const rows = data?.vehicles.filter(row => [row.licensePlate, row.apartmentCode, vehicleTypes[row.vehicleType]]
    .some(value => value.toLowerCase().includes(filter)));
  const editing = Boolean(editor?.id);

  return (
    <main className={layout.page}>
      <AdminHeader title="Xe đăng ký" current={vehiclesPage} />
      <div className={styles.workspace}>
        {editor && (
          <section className={`${styles.card} ${styles.narrowCard}`} aria-labelledby="vehicle-editor">
            <h2 id="vehicle-editor">{editing ? `Ngày cuối gửi xe · ${editor.licensePlate}` : 'Đăng ký xe'}</h2>
            <form className={styles.form} onSubmit={save} key={editor.id ?? 'new'} aria-labelledby="vehicle-editor">
              {!editing && (
                <>
                  <label>Căn hộ
                    <select name="apartmentId" required defaultValue="">
                      <option value="">Chọn căn hộ</option>
                      {data.apartments.map(item => <option key={item.id} value={item.id}>{item.apartmentCode}</option>)}
                    </select>
                  </label>
                  <div className={styles.fields}>
                    <label>Biển số <input name="licensePlate" maxLength={32} required /></label>
                    <label>Loại xe
                      <select name="vehicleType" required defaultValue="">
                        <option value="">Chọn loại xe</option>
                        {Object.entries(vehicleTypes).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                      </select>
                    </label>
                  </div>
                  <label>Ngày đăng ký <input name="registeredDate" type="date" min="1000-01-01" max="9999-12-31" required /></label>
                </>
              )}
              <label>Ngày cuối gửi xe
                <input name="unregisteredDate" type="date" min={editor.registeredDate ?? '1000-01-01'}
                  max="9999-12-31" defaultValue={editor.unregisteredDate ?? ''} />
                <span className={styles.hint}>Để trống nếu xe tiếp tục gửi. Ngày này vẫn tính là ngày gửi xe.</span>
              </label>
              <Feedback notice={formError} />
              <div className={styles.formActions}>
                <button className={styles.primary} type="submit" disabled={busy}>{editing ? 'Lưu ngày cuối gửi' : 'Lưu đăng ký'}</button>
                <button className={styles.secondary} type="button" disabled={busy} onClick={() => setEditor(null)}>Quay lại</button>
              </div>
            </form>
          </section>
        )}
        <section className={styles.card} aria-labelledby="vehicles-list">
          <div className={styles.cardHeading}>
            <h2 id="vehicles-list">Danh sách đăng ký xe</h2>
            <div className={styles.formActions}>
              <a className={styles.textLink} href={monthlyBillingPage}>Lập phí theo tháng</a>
              <button className={styles.secondary} type="button" disabled={busy || !data?.apartments.length}
                onClick={() => openEditor({})}>Thêm đăng ký</button>
            </div>
          </div>
          <Feedback notice={notice} />
          {data && <>
            <input className={styles.directorySearch} type="search" aria-label="Tìm theo biển số, căn hoặc loại xe"
              placeholder="Tìm theo biển số, căn hoặc loại xe" value={query} onChange={event => setQuery(event.target.value)} />
            <DirectoryTable rows={rows} columns={columns} onEdit={openEditor} busy={busy} />
          </>}
          {!data && !notice && <p className={styles.muted} role="status">Đang tải danh sách xe…</p>}
        </section>
      </div>
    </main>
  );
}
