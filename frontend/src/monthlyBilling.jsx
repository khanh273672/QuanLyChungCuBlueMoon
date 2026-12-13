import { useEffect, useRef, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import { campaignPage, feeTypePage, monthlyBillingPage, vehiclesPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import { formatReportAmount } from './reportPresentation.jsx';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/admin/billing';
const parking = new Set(['MOTORBIKE_PARKING', 'CAR_PARKING']);
const supported = new Set([...parking, 'ELECTRICITY', 'WATER', 'INTERNET']);

function InvoiceFields({ apartments, rows, addRow, removeRow, busy }) {
  return (
    <>
      <label>Nhà cung cấp <input name="providerName" required maxLength={160} /></label>
      {rows.map((id, index) => (
        <div key={id} className={styles.invoiceRow} role="group" aria-label={`Hóa đơn ${index + 1}`}>
          <label>Căn hộ
            <select name="invoiceApartment" defaultValue="" required>
              <option value="">Chọn căn</option>
              {apartments.map(item => <option key={item.id} value={item.id}>{item.apartmentCode}</option>)}
            </select>
          </label>
          <label>Mã hóa đơn <input name="invoiceRef" required maxLength={120} /></label>
          <label>Số tiền (đồng) <input name="invoiceAmount" inputMode="numeric" pattern="[0-9]{1,18}" required /></label>
          {rows.length > 1 && <button className={styles.secondary} type="button" onClick={() => removeRow(id)}
            disabled={busy} aria-label={`Bỏ dòng hóa đơn ${index + 1}`}>Bỏ dòng</button>}
        </div>
      ))}
      <div><button className={styles.secondary} type="button" onClick={addRow} disabled={busy || rows.length >= 500}>
        Thêm dòng hóa đơn
      </button></div>
    </>
  );
}

function BillingPreview({ result, isParking, busy, onCreate }) {
  return (
    <section className={styles.card} aria-labelledby="billing-preview">
      <h2 id="billing-preview">Xem trước khoản phải thu</h2>
      <div className={styles.campaignInfo}>
        <span>{result.apartmentCount} căn hộ</span>
        <strong>Tổng phải thu {formatReportAmount(result.totalDue)}</strong>
      </div>
      <div className={styles.tableWrap}>
        <table>
          <thead><tr><th scope="col">Căn hộ</th><th scope="col">{isParking ? 'Biển số' : 'Mã hóa đơn'}</th>
            <th scope="col">Số tiền</th></tr></thead>
          <tbody>
            {result.rows.map((row, index) => (
              <tr key={index}><th scope="row">{row.apartmentCode}</th><td>{row.reference}</td>
                <td>{formatReportAmount(row.amount)}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
      <button type="button" className={styles.primary} disabled={busy} onClick={onCreate}>Tạo đợt thu</button>
    </section>
  );
}

export default function MonthlyBillingPage() {
  const [catalog, setCatalog] = useState(null);
  const [typeId, setTypeId] = useState('');
  const [invoiceIds, setInvoiceIds] = useState([0]);
  const nextId = useRef(1);
  const [preview, setPreview] = useState(null);
  const [created, setCreated] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);
  const feeType = catalog?.types.find(type => String(type.id) === typeId);
  const isParking = feeType && parking.has(feeType.category);

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([campaignRequest('/api/fee-types', options), campaignRequest('/api/admin/apartments', options)])
      .then(([types, apartments]) => {
        if (!controller.signal.aborted) setCatalog({ types: types.filter(type => supported.has(type.category)), apartments });
      })
      .catch(error => {
        if (!controller.signal.aborted) setNotice({ error: true, message: error.message });
      });
    return () => controller.abort();
  }, []);

  function invalidate() {
    setPreview(null);
    setCreated(null);
    setNotice(null);
  }

  async function view(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const body = {
      feeTypeId: Number(typeId), name: fields.get('name').trim(), month: fields.get('month'),
      dueDate: fields.get('dueDate') || null,
    };
    if (isParking) {
      if (fields.get('unitPrice')) body.unitPrice = fields.get('unitPrice');
    } else {
      body.providerName = fields.get('providerName').trim();
      const apartments = fields.getAll('invoiceApartment');
      const references = fields.getAll('invoiceRef');
      const amounts = fields.getAll('invoiceAmount');
      body.invoices = apartments.map((value, index) => ({
        apartmentId: Number(value), reference: references[index].trim(), amount: amounts[index],
      }));
      if (body.invoices.some(item => !item.reference || BigInt(item.amount) === 0n) || !body.providerName) {
        setNotice({ error: true, message: 'Nhập nhà cung cấp, mã hóa đơn và số tiền lớn hơn 0.' });
        return;
      }
    }
    setBusy(true);
    invalidate();
    try {
      const result = await campaignRequest(`${endpoint}/preview`, { method: 'POST', body });
      setPreview({ body, result });
    } catch (error) {
      setNotice({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  async function create() {
    setBusy(true);
    setNotice(null);
    try {
      const createdCampaign = await campaignRequest(endpoint, {
        method: 'POST', body: { ...preview.body, previewRevision: preview.result.revision },
      });
      setCreated(createdCampaign);
      setPreview(null);
    } catch (error) {
      setNotice({ error: true, message: error.message });
      setPreview(null);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className={layout.page}>
      <AdminHeader title="Lập phí theo tháng" current={monthlyBillingPage} />
      <div className={styles.workspace}>
        <section className={styles.card} aria-labelledby="monthly-billing">
          <div className={styles.cardHeading}>
            <h2 id="monthly-billing">Phí gửi xe và hóa đơn thu hộ</h2>
            <div className={styles.formActions}>
              <a className={styles.textLink} href={vehiclesPage}>Xe đăng ký</a>
              <a className={styles.textLink} href={feeTypePage}>Loại phí</a>
            </div>
          </div>
          <Feedback notice={notice} />
          {created && <p className={styles.success} role="status">
            Đã tạo đợt “{created.name}”. <a href={`${campaignPage}?campaignId=${created.id}`}>Mở đợt thu</a>
          </p>}
          {catalog ? (
            <form onSubmit={view} onChange={invalidate} aria-labelledby="monthly-billing">
              <fieldset className={`${styles.form} ${styles.billingFields}`} disabled={busy}>
                <div className={styles.fields}>
                  <label>Loại phí
                    <select value={typeId} required onChange={event => {
                      setTypeId(event.target.value);
                      setInvoiceIds([0]);
                    }}>
                      <option value="">Chọn loại phí</option>
                      {catalog.types.map(type => <option key={type.id} value={type.id}>{type.name}</option>)}
                    </select>
                  </label>
                  <label>Tên đợt thu <input name="name" required maxLength={180} /></label>
                  <label>Kỳ thu <input name="month" type="month" min="1000-01" max="9999-12" required /></label>
                  <label>Hạn đóng <input name="dueDate" type="date" min="1000-01-01" max="9999-12-31" /></label>
                </div>
                {isParking && (
                  <>
                    <label>Đơn giá mỗi xe (đồng)
                      <input name="unitPrice" inputMode="numeric" pattern="[0-9]{1,14}" />
                      <span className={styles.hint}>Bỏ trống để dùng đơn giá có hiệu lực hoặc đơn giá mặc định của loại phí.</span>
                    </label>
                    <p className={styles.muted}>Tính trọn tháng cho xe đang gửi vào ngày đầu kỳ.</p>
                  </>
                )}
                {feeType && !isParking && (
                  <InvoiceFields key={typeId} apartments={catalog.apartments} rows={invoiceIds} busy={busy}
                    addRow={() => {
                      const id = nextId.current++;
                      setInvoiceIds(current => [...current, id]);
                      invalidate();
                    }}
                    removeRow={id => {
                      setInvoiceIds(current => current.filter(row => row !== id));
                      invalidate();
                    }} />
                )}
                <button type="submit" className={styles.primary} disabled={!feeType}>Xem trước</button>
              </fieldset>
            </form>
          ) : !notice && <p className={styles.muted} role="status">Đang tải loại phí và căn hộ…</p>}
        </section>
        {preview && <BillingPreview result={preview.result} isParking={isParking} busy={busy} onCreate={create} />}
      </div>
    </main>
  );
}
