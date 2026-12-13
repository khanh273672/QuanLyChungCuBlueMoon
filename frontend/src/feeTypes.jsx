import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { campaignForFeeType, feeTypePage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/fee-types';
const groups = {
  CONTRIBUTION: 'Đóng góp tự nguyện',
  MANAGEMENT: 'Phí quản lý',
  SERVICE: 'Phí dịch vụ',
  MOTORBIKE_PARKING: 'Gửi xe máy',
  CAR_PARKING: 'Gửi ô tô',
  ELECTRICITY: 'Điện',
  WATER: 'Nước',
  INTERNET: 'Internet',
};
const pricing = { PER_APARTMENT: 'Theo căn', PER_M2: 'Theo diện tích' };
const wholeNumber = new Intl.NumberFormat('vi-VN');

function displayPrice(type) {
  if (!type.mandatory) return 'Theo lần đóng';
  if (type.unitPriceExact == null) return 'Nhập khi tạo đợt';
  const [whole, fraction] = type.unitPriceExact.split('.');
  const decimal = fraction ? ',' + fraction : '';
  const unit = type.pricingMethod === 'PER_M2' ? 'đ/m²' : 'đ/căn';
  return `${wholeNumber.format(BigInt(whole))}${decimal} ${unit}`;
}

function FeeTypeForm({ type, busy, notice, onSave, onCancel }) {
  const [category, setCategory] = useState(type?.category ?? '');
  const [method, setMethod] = useState(type?.pricingMethod ?? 'PER_APARTMENT');
  const mandatory = category !== 'CONTRIBUTION';
  const heading = type ? 'Sửa loại phí' : 'Thêm loại phí';

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const saved = await onSave({
      name: fields.get('name').trim(),
      category,
      mandatory,
      pricingMethod: mandatory ? method : 'PER_APARTMENT',
      unitPrice: mandatory && fields.get('unitPrice') ? fields.get('unitPrice') : null,
      description: fields.get('description').trim(),
    });
    if (saved && !type) {
      form.reset();
      setCategory('');
      setMethod('PER_APARTMENT');
    }
  }

  return (
    <section className={styles.card} aria-labelledby="fee-type-form-title">
      <h2 id="fee-type-form-title">{heading}</h2>
      <form className={styles.form} aria-label={heading} onSubmit={submit}>
        <label>Tên loại phí<input name="name" defaultValue={type?.name} maxLength={150} required autoFocus={Boolean(type)} /></label>
        <label>
          Nhóm phí
          <select value={category} onChange={event => setCategory(event.target.value)} required disabled={type?.usedByCampaigns}>
            <option value="">Chọn nhóm phí</option>
            {Object.entries(groups).map(([code, label]) => <option key={code} value={code}>{label}</option>)}
          </select>
          {type?.usedByCampaigns && <span className={styles.hint}>Nhóm phí đã được dùng trong đợt thu.</span>}
        </label>
        {category && mandatory && (
          <>
            <label>
              Cách tính
              <select value={method} onChange={event => setMethod(event.target.value)}>
                {Object.entries(pricing).map(([code, label]) => <option key={code} value={code}>{label}</option>)}
              </select>
            </label>
            <label>
              {method === 'PER_M2' ? 'Đơn giá mặc định (đồng/m²)' : 'Đơn giá mặc định (đồng/căn)'}
              <input name="unitPrice" type="number" min="0" step="0.0001" defaultValue={type?.unitPriceExact ?? ''} />
              <span className={styles.hint}>Để trống nếu muốn nhập đơn giá khi tạo đợt thu.</span>
            </label>
          </>
        )}
        <label>Mô tả (nếu có)<textarea name="description" rows={3} defaultValue={type?.description} maxLength={500} /></label>
        <Feedback notice={notice} />
        {notice?.feeType && (
          <a className={styles.textLink} href={campaignForFeeType(notice.feeType.id)}>Tạo đợt với loại phí này</a>
        )}
        <div className={styles.formActions}>
          <button className={styles.primary} type="submit" disabled={busy}>{type ? 'Lưu thay đổi' : 'Thêm loại phí'}</button>
          {type && <button className={styles.secondary} type="button" disabled={busy} onClick={onCancel}>Hủy sửa</button>}
        </div>
      </form>
    </section>
  );
}

function FeeTypeTable({ types, busy, onEdit }) {
  return (
    <section className={styles.card} aria-labelledby="fee-type-list-title">
      <h2 id="fee-type-list-title">Danh mục loại phí</h2>
      {types.length === 0 ? <p className={styles.muted}>Chưa có loại phí.</p> : (
        <div className={styles.tableWrap}>
          <table>
            <thead>
              <tr><th scope="col">Loại phí</th><th scope="col">Cách tính</th><th scope="col">Đơn giá</th><th scope="col">Thao tác</th></tr>
            </thead>
            <tbody>
              {types.map(type => (
                <tr key={type.id}>
                  <th scope="row">{type.name}<span className={styles.category}>{groups[type.category]}</span></th>
                  <td>{type.mandatory ? pricing[type.pricingMethod] : 'Tự nguyện'}</td>
                  <td>{displayPrice(type)}</td>
                  <td className={styles.itemActions}>
                    <button type="button" className={styles.secondary} onClick={() => onEdit(type)} disabled={busy}>Sửa</button>
                    <a className={styles.textLink} href={campaignForFeeType(type.id)}>Tạo đợt</a>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function FeeTypePage() {
  const [types, setTypes] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loadError, setLoadError] = useState('');
  const editing = types?.find(type => type.id === editingId);

  useEffect(() => {
    const controller = new AbortController();
    campaignRequest(endpoint, { signal: controller.signal })
      .then(items => {
        if (!controller.signal.aborted) setTypes(items);
      })
      .catch(error => {
        if (!controller.signal.aborted) setLoadError(error.message);
      });
    return () => controller.abort();
  }, []);

  function selectType(type) {
    setEditingId(type?.id ?? null);
    setNotice(null);
  }

  async function save(body) {
    setBusy(true);
    setNotice(null);
    try {
      const path = editing ? `${endpoint}/${editing.id}` : endpoint;
      const saved = await campaignRequest(path, { method: editing ? 'PUT' : 'POST', body });
      setTypes(items => editing ? items.map(type => type.id === saved.id ? saved : type) : [...items, saved]);
      setNotice({ feeType: saved, message: editing ? `Đã lưu “${saved.name}”.` : `Đã thêm “${saved.name}”.` });
      return true;
    } catch (error) {
      setNotice({ error: true, message: error.message });
      return false;
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className={layout.page}>
      <AdminHeader title="Loại phí" current={feeTypePage} />
      {loadError ? <p className={styles.alert} role="alert">{loadError}</p>
        : !types ? <p className={styles.muted} role="status">Đang tải loại phí…</p>
          : (
            <div className={styles.feeTypeColumns}>
              <FeeTypeForm key={editing?.id ?? 'new'} type={editing} busy={busy}
                notice={notice} onSave={save} onCancel={() => selectType(null)} />
              <FeeTypeTable types={types} busy={busy} onEdit={selectType} />
            </div>
          )}
    </main>
  );
}
