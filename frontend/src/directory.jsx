import { useEffect, useRef, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { apartmentsPage, residentLinksPage, residentsPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const apartmentsApi = '/api/admin/apartments';
const apartmentStatuses = { OCCUPIED: 'Đang có người ở', VACANT: 'Còn trống', RENT: 'Cho thuê' };
const residenceStatuses = { PERMANENT: 'Thường trú', TEMPORARY: 'Tạm trú', ABSENT: 'Tạm vắng' };
const areaFormat = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });

function searchable(value) {
  return String(value ?? '').toLowerCase().normalize('NFD').replace(/\p{Diacritic}/gu, '').replaceAll('đ', 'd');
}

function StatusField({ name, label, initial, statuses }) {
  return (
    <label>
      {label}
      <select name={name} defaultValue={initial} required>
        <option value="">Chọn trạng thái</option>
        {Object.entries(statuses).map(([status, text]) => <option key={status} value={status}>{text}</option>)}
      </select>
    </label>
  );
}

function ApartmentFields({ record }) {
  return (
    <>
      <label>Mã căn hộ <input name="apartmentCode" maxLength={32} defaultValue={record.apartmentCode} required /></label>
      <div className={styles.fields}>
        <label>Tầng <input type="number" name="floor" step="1" defaultValue={record.floor} required /></label>
        <label>Diện tích (m²) <input type="number" name="area" min="0.01" max="99999999.99" step="0.01"
          defaultValue={record.area} required /></label>
      </div>
      <StatusField name="status" label="Tình trạng căn hộ" initial={record.status ?? ''} statuses={apartmentStatuses} />
    </>
  );
}

function ResidentFields({ record, apartments }) {
  return (
    <>
      <label>Họ và tên <input name="fullName" maxLength={150} defaultValue={record.fullName} required /></label>
      <label>
        Căn hộ
        <select name="apartmentId" defaultValue={record.apartmentId ?? ''} required>
          <option value="">Chọn căn hộ</option>
          {apartments.map(apartment => <option key={apartment.id} value={apartment.id}>{apartment.apartmentCode}</option>)}
        </select>
      </label>
      <div className={styles.fields}>
        <label>Ngày sinh <input name="dateOfBirth" type="date" defaultValue={record.dateOfBirth} required /></label>
        <label>CCCD <input name="cccd" maxLength={32} defaultValue={record.cccd} required /></label>
        <label>Giới tính <input name="gender" maxLength={32} defaultValue={record.gender} required /></label>
        <label>Quan hệ với chủ hộ <input name="relationship" maxLength={64} defaultValue={record.relationship} required /></label>
      </div>
      <StatusField name="residenceStatus" label="Tình trạng cư trú" initial={record.residenceStatus ?? ''}
        statuses={residenceStatuses} />
    </>
  );
}

function DirectoryTable({ rows, columns, onEdit, busy }) {
  if (!rows.length) return <p className={styles.muted}>Không tìm thấy hồ sơ phù hợp.</p>;
  return (
    <div className={styles.tableWrap}>
      <table>
        <thead><tr>
          {columns.map(([label]) => <th key={label} scope="col">{label}</th>)}
          <th scope="col">Thao tác</th>
        </tr></thead>
        <tbody>
          {rows.map(row => (
            <tr key={row.id}>
              {columns.map(([label, value], index) => index === 0
                ? <th key={label} scope="row">{value(row)}</th>
                : <td key={label}>{value(row)}</td>)}
              <td><button type="button" disabled={busy} className={styles.secondary}
                aria-label={`Sửa ${columns[0][1](row)}`} onClick={() => onEdit(row)}>Sửa</button></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function DirectoryPage({ page, endpoint, entity, title, searchLabel, searchValues, columns, Fields }) {
  const [entries, setEntries] = useState(null);
  const [apartments, setApartments] = useState([]);
  const [query, setQuery] = useState('');
  const [editor, setEditor] = useState(null);
  const [version, setVersion] = useState(0);
  const [busy, setBusy] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [notice, setNotice] = useState(null);
  const [formError, setFormError] = useState(null);
  const editorHeading = useRef(null);
  const residentDirectory = page === residentsPage;

  useEffect(() => {
    const request = new AbortController();
    const options = { signal: request.signal };
    Promise.all([
      campaignRequest(endpoint, options),
      residentDirectory ? campaignRequest(apartmentsApi, options) : [],
    ]).then(([rows, available]) => {
      if (request.signal.aborted) return;
      setEntries(rows);
      setApartments(available);
      setLoadError('');
    }).catch(error => {
      if (!request.signal.aborted) setLoadError(error.message);
    });
    return () => request.abort();
  }, [endpoint, residentDirectory, version]);

  useEffect(() => {
    if (editor) editorHeading.current?.focus();
  }, [editor]);

  function openEditor(record) {
    setEditor(record);
    setFormError(null);
    setNotice(null);
  }

  async function save(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    const editing = Boolean(editor.id);
    setBusy(true);
    setFormError(null);
    try {
      await campaignRequest(editing ? `${endpoint}/${editor.id}` : endpoint,
        { method: editing ? 'PUT' : 'POST', body });
      setEditor(null);
      setQuery('');
      setNotice({ message: editing ? `Đã cập nhật ${entity}.` : `Đã thêm ${entity}.` });
      setVersion(current => current + 1);
    } catch (error) {
      setFormError({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  const normalizedQuery = searchable(query.trim());
  const visible = entries?.filter(row => searchValues(row).some(value => searchable(value).includes(normalizedQuery)));

  return (
    <main className={layout.page}>
      <AdminHeader title={title} current={page} />
      <div className={styles.workspace}>
        {editor && (
          <section className={`${styles.card} ${styles.narrowCard}`} aria-labelledby="directory-editor">
            <h2 id="directory-editor" ref={editorHeading} tabIndex={-1}>{editor.id ? `Sửa ${entity}` : `Thêm ${entity}`}</h2>
            <form className={styles.form} key={editor.id ?? 'new'} onSubmit={save}>
              <Fields record={editor} apartments={apartments} />
              <Feedback notice={formError} />
              <div className={styles.formActions}>
                <button className={styles.primary} type="submit" disabled={busy}>{editor.id ? 'Lưu thay đổi' : `Lưu ${entity}`}</button>
                <button className={styles.secondary} type="button" disabled={busy} onClick={() => setEditor(null)}>Hủy</button>
              </div>
            </form>
          </section>
        )}
        <section className={styles.card} aria-labelledby="directory-list">
          <div className={styles.cardHeading}>
            <h2 id="directory-list">{`Danh sách ${entity}`}</h2>
            <div className={styles.formActions}>
              {residentDirectory && <a className={styles.textLink} href={residentLinksPage}>Quản lý liên kết tài khoản</a>}
              <button className={styles.secondary} type="button" disabled={busy || !entries}
                onClick={() => openEditor({})}>{`Thêm ${entity}`}</button>
              <button className={styles.secondary} type="button" disabled={busy}
                onClick={() => setVersion(current => current + 1)}>Làm mới</button>
            </div>
          </div>
          <Feedback notice={notice} />
          {loadError && <Feedback notice={{ message: loadError, error: true }} />}
          {entries ? (
            <>
              <input className={styles.directorySearch} type="search" aria-label={searchLabel}
                placeholder={searchLabel} value={query} onChange={event => setQuery(event.target.value)} />
              <DirectoryTable rows={visible} columns={columns} onEdit={openEditor} busy={busy} />
            </>
          ) : !loadError && <p className={styles.muted} role="status">Đang tải danh sách…</p>}
        </section>
      </div>
    </main>
  );
}

export function ApartmentsPage() {
  return (
    <DirectoryPage page={apartmentsPage} endpoint={apartmentsApi} title="Quản lý căn hộ" entity="căn hộ"
      searchLabel="Tìm theo mã căn hoặc tầng" searchValues={row => [row.apartmentCode, row.floor]}
      columns={[
        ['Mã căn hộ', row => row.apartmentCode],
        ['Tầng', row => row.floor],
        ['Diện tích', row => `${areaFormat.format(row.area)} m²`],
        ['Tình trạng', row => apartmentStatuses[row.status]],
      ]} Fields={ApartmentFields} />
  );
}

export function ResidentsPage() {
  return (
    <DirectoryPage page={residentsPage} endpoint="/api/admin/residents" title="Quản lý cư dân" entity="cư dân"
      searchLabel="Tìm theo tên, mã căn, CCCD hoặc tài khoản"
      searchValues={row => [row.fullName, row.apartmentCode, row.cccd, row.username]}
      columns={[
        ['Họ và tên', row => row.fullName],
        ['Căn hộ', row => row.apartmentCode],
        ['Quan hệ với chủ hộ', row => row.relationship],
        ['Cư trú', row => residenceStatuses[row.residenceStatus]],
        ['Tài khoản', row => row.username ?? 'Chưa liên kết'],
      ]} Fields={ResidentFields} />
  );
}
