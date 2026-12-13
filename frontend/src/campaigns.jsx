import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import Feedback from './Feedback.jsx';
import CampaignControls from './campaignControls.jsx';
import { campaignPage, mandatoryFeePage, monthlyBillingPage, reportPage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const campaignsApi = '/api/fee-campaigns';
const paymentsApi = '/api/payments';
const today = () => new Date().toLocaleDateString('sv-SE');
const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const paymentStatus = { PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', VOID: 'Đã hủy' };

function CampaignForm({ types, apartments, onCreate, busy, notice }) {
  const [selectedType, setSelectedType] = useState(() => {
    const requested = new URLSearchParams(window.location.search).get('feeTypeId');
    return types.some(type => String(type.id) === requested) ? requested : '';
  });
  const feeType = types.find(type => String(type.id) === selectedType);

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const name = fields.get('name').trim();
    const body = { feeTypeId: Number(selectedType), name, startDate: fields.get('startDate') };
    if (fields.get('endDate')) body.endDate = fields.get('endDate');
    if (feeType.mandatory) {
      if (fields.get('dueDate')) body.dueDate = fields.get('dueDate');
      if (fields.get('amountDue')) body.amountDue = fields.get('amountDue');
      const apartmentIds = fields.getAll('apartmentIds').map(Number);
      if (apartmentIds.length) body.apartmentIds = apartmentIds;
    }
    if (await onCreate(body)) form.reset();
  }

  return (
    <section className={styles.card} aria-labelledby="create-campaign-title">
      <div className={styles.cardHeading}>
        <h2 id="create-campaign-title">Tạo đợt thu</h2>
        <a className={styles.textLink} href={monthlyBillingPage}>Lập phí theo tháng</a>
      </div>
      <form className={styles.form} aria-label="Tạo đợt thu" onSubmit={submit}>
        <label>
          Loại phí
          <select value={selectedType} onChange={event => setSelectedType(event.target.value)} required>
            <option value="">Chọn loại phí</option>
            {types.map(type => <option key={type.id} value={type.id}>{type.name}</option>)}
          </select>
        </label>
        <label>Tên đợt thu<input name="name" required maxLength={180} /></label>
        <div className={styles.fields}>
          <label>Ngày bắt đầu<input type="date" name="startDate" defaultValue={today()} required /></label>
          <label>Ngày kết thúc<input type="date" name="endDate" /></label>
        </div>
        {feeType?.mandatory && (
          <>
            <div className={styles.fields}>
              <label>
                {feeType.pricingMethod === 'PER_M2' ? 'Đơn giá (đồng/m²)' : 'Đơn giá (đồng/căn)'}
                <input type="number" name="amountDue" min="0.0001" step="0.0001"
                  placeholder={feeType.unitPriceExact ?? undefined}
                  required={feeType.unitPrice == null || feeType.unitPrice <= 0} />
              </label>
              <label>Hạn đóng<input type="date" name="dueDate" /></label>
            </div>
            <details className={styles.apartments}>
              <summary>Chọn căn áp dụng</summary>
              <p>Bỏ trống để áp dụng cho tất cả căn hộ.</p>
              <div>
                {apartments.map(apartment => (
                  <label key={apartment.id}>
                    <input type="checkbox" name="apartmentIds" value={apartment.id} />
                    {apartment.apartmentCode}
                  </label>
                ))}
              </div>
            </details>
          </>
        )}
        <Feedback notice={notice} />
        <button className={styles.primary} type="submit" disabled={busy || types.length === 0}>Tạo đợt thu</button>
      </form>
    </section>
  );
}

function PaymentForm({ campaign, apartments, onRecord, busy, notice }) {
  const [apartmentId, setApartmentId] = useState('');
  const amountDue = apartments.find(apartment => String(apartment.id) === apartmentId)?.amountDue;

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const body = {
      campaignId: campaign.id,
      apartmentId: Number(fields.get('apartmentId')),
      receiptNo: fields.get('receiptNo').trim(),
      amount: fields.get('amount'),
      method: fields.get('method'),
      transactionRef: fields.get('transactionRef').trim(),
    };
    if (await onRecord(body)) {
      form.reset();
      setApartmentId('');
    }
  }

  return (
    <form className={styles.form} aria-label="Ghi nhận khoản thu" onSubmit={submit}>
      <div className={styles.fields}>
        <label>
          Căn hộ
          <select name="apartmentId" value={apartmentId} onChange={event => setApartmentId(event.target.value)} required>
            <option value="">Chọn căn hộ</option>
            {apartments.map(apartment => <option key={apartment.id} value={apartment.id}>{apartment.apartmentCode}</option>)}
          </select>
        </label>
        <label>
          Số tiền (đồng)
          <input name="amount" inputMode="numeric" pattern="[0-9]{1,18}" required />
          {Number.isSafeInteger(amountDue) && <span className={styles.hint}>Phải thu {money.format(amountDue)}</span>}
        </label>
      </div>
      <div className={styles.fields}>
        <label>Mã biên nhận<input name="receiptNo" maxLength={64} required /></label>
        <label>
          Phương thức
          <select name="method">
            <option value="CASH">Tiền mặt</option>
            <option value="TRANSFER">Chuyển khoản</option>
          </select>
        </label>
      </div>
      <label>Mã giao dịch (nếu có)<input name="transactionRef" maxLength={120} /></label>
      <Feedback notice={notice} />
      <button className={styles.primary} type="submit" disabled={busy || apartments.length === 0}>Ghi nhận khoản thu</button>
    </form>
  );
}

function MonthlyItems({ items }) {
  return (
    <section className={styles.card} aria-labelledby="monthly-items">
      <h2 id="monthly-items">Chi tiết khoản phải thu theo tháng</h2>
      <div className={styles.tableWrap}>
        <table>
          <thead><tr><th scope="col">Căn hộ</th><th scope="col">Kỳ thu</th><th scope="col">Xe hoặc hóa đơn</th>
            <th scope="col">Số tiền</th></tr></thead>
          <tbody>{items.map(item => (
            <tr key={item.id}>
              <th scope="row">{item.apartmentCode}</th><td>{item.month.split('-').reverse().join('/')}</td>
              <td>{item.plate ?? `${item.providerName} · ${item.providerRef}`}</td>
              <td>{money.format(BigInt(item.amount))}</td>
            </tr>
          ))}</tbody>
        </table>
      </div>
    </section>
  );
}

function PaymentTable({ campaign, rows, onConfirm, onReject, onVoid, busy, notice }) {
  const [reviewId, setReviewId] = useState(null);
  return (
    <section className={styles.card} aria-labelledby="recorded-payments">
      <div className={styles.cardHeading}>
        <h2 id="recorded-payments">Các khoản đã ghi nhận</h2>
        {campaign && (
          <a className={styles.textLink}
            href={(campaign.mandatory ? mandatoryFeePage : reportPage) + '?' + new URLSearchParams({ campaignId: campaign.id })}>
            Xem thống kê đợt này
          </a>
        )}
      </div>
      <Feedback notice={notice} />
      {!rows ? <p className={styles.muted}>{campaign ? 'Đang tải khoản thu…' : 'Chọn một đợt thu để xem các khoản đã ghi nhận.'}</p>
        : rows.length === 0 ? <p className={styles.muted}>Đợt này chưa có khoản thu.</p>
        : (
          <div className={styles.tableWrap}>
            <table>
              <thead>
                <tr>
                  <th scope="col">Biên nhận</th><th scope="col">Căn hộ</th><th scope="col">Số tiền</th>
                  <th scope="col">Phương thức</th><th scope="col">Trạng thái</th><th scope="col">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(row => {
                  const canManage = campaign.status !== 'DRAFT';
                  const canConfirm = canManage && row.status === 'PENDING';
                  const canVoid = canManage && !row.residentSubmitted && (canConfirm || row.status === 'CONFIRMED');
                  return (
                    <tr key={row.id}>
                      <th scope="row" className={styles.receipt}>
                        {row.receiptNo}
                        {row.transactionRef && <span className={styles.category}>
                          {row.residentSubmitted ? 'Cư dân gửi · ' : ''}Mã GD {row.transactionRef}
                        </span>}
                      </th>
                      <td>{row.apartmentCode}</td>
                      <td className={styles.money}>{money.format(BigInt(row.amount))}</td>
                      <td>{row.method === 'TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}</td>
                      <td><span className={styles.badge} data-status={row.status}>
                        {row.status === 'VOID' && row.residentSubmitted ? 'Đã từ chối' : paymentStatus[row.status]}
                      </span></td>
                      <td>
                        {(canConfirm || canVoid) && (
                          <div className={styles.paymentReview}>
                            {row.id === reviewId ? (
                              <>
                                {row.residentSubmitted ? (
                                  <>
                                    <span className={styles.hint}>Đối chiếu mã giao dịch và số tiền.</span>
                                    <button className={styles.primary} type="button" disabled={busy}
                                      onClick={() => onConfirm(row)}>Đã đối chiếu, xác nhận</button>
                                    <button className={styles.secondary} type="button" disabled={busy}
                                      onClick={() => onReject(row)}>Từ chối khoản nộp</button>
                                  </>
                                ) : (
                                  <>
                                    <span className={styles.hint}>
                                      Biên nhận vẫn còn trong lịch sử. {canConfirm
                                        ? 'Hủy sẽ giải phóng số tiền đang chờ xác nhận.'
                                        : 'Hủy sẽ giảm số tiền đã thu.'}
                                    </span>
                                    <button className={styles.primary} type="button" disabled={busy}
                                      onClick={() => onVoid(row)}>Xác nhận hủy</button>
                                  </>
                                )}
                                <button className={styles.secondary} type="button" disabled={busy}
                                  onClick={() => setReviewId(null)}>Quay lại</button>
                              </>
                            ) : (
                              <>
                                {canConfirm && <button className={styles.secondary} type="button" disabled={busy}
                                  onClick={() => row.residentSubmitted ? setReviewId(row.id) : onConfirm(row)}>
                                  {row.residentSubmitted ? 'Đối chiếu' : 'Xác nhận'}
                                </button>}
                                {canVoid && <button className={styles.secondary} type="button" disabled={busy}
                                  onClick={() => setReviewId(row.id)}>Hủy ghi nhận</button>}
                              </>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
    </section>
  );
}

export default function CampaignPage() {
  const [catalog, setCatalog] = useState(null);
  const [selectedId, setSelectedId] = useState('');
  const [details, setDetails] = useState(null);
  const [version, setVersion] = useState(0);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [detailError, setDetailError] = useState('');
  const campaign = catalog?.campaigns.find(item => String(item.id) === selectedId);
  const activeDetails = details?.id === selectedId ? details : null;

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([
      campaignRequest(campaignsApi, options),
      campaignRequest('/api/fee-types', options),
      campaignRequest('/api/admin/apartments', options),
    ]).then(([campaigns, types, apartments]) => {
      if (controller.signal.aborted) return;
      setCatalog({ campaigns, types, apartments });
      const requested = new URLSearchParams(window.location.search).get('campaignId');
      setSelectedId(campaigns.some(item => String(item.id) === requested) ? requested : String(campaigns[0]?.id ?? ''));
    }).catch(error => {
      if (!controller.signal.aborted) setLoadError(error.message);
    });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([
      campaignRequest(`${campaignsApi}/${selectedId}/charges`, options),
      campaignRequest(paymentsApi + '?' + new URLSearchParams({ campaignId: selectedId }), options),
      campaignRequest(`/api/admin/billing/${selectedId}/items`, options),
    ]).then(([charges, payments, billingItems]) => {
      if (!controller.signal.aborted) setDetails({ id: selectedId, charges, payments, billingItems });
    }).catch(error => {
      if (!controller.signal.aborted) setDetailError(error.message);
    });
    return () => controller.abort();
  }, [selectedId, version]);

  function chooseCampaign(id) {
    setSelectedId(String(id));
    setDetailError('');
    const url = campaignPage + '?' + new URLSearchParams({ campaignId: id });
    window.history.replaceState(null, '', url);
  }

  async function run(section, action) {
    setBusy(true);
    setNotice(null);
    try {
      const message = await action();
      setNotice({ section, message });
      return true;
    } catch (error) {
      setNotice({ section, message: error.message, error: true });
      return false;
    } finally {
      setBusy(false);
    }
  }

  function create(body) {
    return run('create', async () => {
      const created = await campaignRequest(campaignsApi, { method: 'POST', body });
      setCatalog(current => ({ ...current, campaigns: [created, ...current.campaigns] }));
      chooseCampaign(created.id);
      return `Đã tạo đợt “${created.name}”.`;
    });
  }

  function record(body) {
    return run('record', async () => {
      const payment = await campaignRequest(paymentsApi, { method: 'POST', body });
      setVersion(current => current + 1);
      return `Biên nhận ${payment.receiptNo} · ${paymentStatus[payment.status]}.`;
    });
  }

  function manageCampaign(suffix, method, body, resultLabel) {
    return run('manage', async () => {
      const updated = await campaignRequest(`${campaignsApi}/${campaign.id}${suffix}`, { method, body });
      setCatalog(current => ({
        ...current,
        campaigns: current.campaigns.map(item => item.id === updated.id ? updated : item),
      }));
      setDetails(null);
      setDetailError('');
      setVersion(current => current + 1);
      return `${resultLabel} “${updated.name}”.`;
    });
  }

  function changePayment(payment, action, label) {
    return run('payment', async () => {
      await campaignRequest(`${paymentsApi}/${payment.id}/${action}`, { method: 'PATCH' });
      setVersion(current => current + 1);
      return `Đã ${label} biên nhận ${payment.receiptNo}.`;
    });
  }

  const noticeFor = section => notice?.section === section ? notice : null;

  return (
    <main className={layout.page}>
      <AdminHeader title="Đợt thu và thu phí" current={campaignPage} />
      {loadError ? <p className={styles.alert} role="alert">{loadError}</p>
        : !catalog ? <p className={styles.muted} role="status">Đang tải đợt thu…</p>
        : (
          <div className={styles.workspace}>
            <div className={styles.columns}>
              <CampaignForm types={catalog.types} apartments={catalog.apartments}
                onCreate={create} busy={busy} notice={noticeFor('create')} />
              <section className={styles.card} aria-labelledby="manage-campaign-title">
                <h2 id="manage-campaign-title">Quản lý đợt thu</h2>
                <label className={styles.campaignSelect}>
                  Đợt thu
                  <select value={selectedId} disabled={busy || catalog.campaigns.length === 0} onChange={event => {
                    setNotice(null);
                    chooseCampaign(event.target.value);
                  }}>
                    {!catalog.campaigns.length && <option value="">Chưa có đợt thu</option>}
                    {catalog.campaigns.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
                  </select>
                </label>
                {campaign && (
                  <CampaignControls key={campaign.id} campaign={campaign} charges={activeDetails?.charges}
                    fixedPeriod={Boolean(activeDetails?.billingItems.length)}
                    busy={busy} notice={noticeFor('manage')}
                    onEdit={body => manageCampaign('', 'PUT', body, 'Đã cập nhật đợt')}
                    onClose={() => manageCampaign('/status', 'PATCH', { status: 'CLOSED' }, 'Đã đóng đợt')} />
                )}
                {detailError ? (
                  <>
                    <p className={styles.alert} role="alert">{detailError}</p>
                    <button className={styles.secondary} type="button" onClick={() => {
                      setDetailError('');
                      setVersion(current => current + 1);
                    }}>Tải lại khoản thu</button>
                  </>
                )
                  : campaign?.status === 'OPEN' && activeDetails ? (
                    <>
                      <h3 className={styles.paymentHeading}>Ghi nhận khoản thu</h3>
                      <PaymentForm key={selectedId} campaign={campaign} onRecord={record} busy={busy}
                        apartments={campaign.mandatory
                          ? activeDetails.charges.map(charge => ({
                            id: charge.apartmentId,
                            apartmentCode: charge.apartmentCode,
                            amountDue: charge.amountDue,
                          }))
                          : catalog.apartments}
                        notice={noticeFor('record')} />
                    </>
                  ) : campaign?.status === 'OPEN' ? <p className={styles.muted}>Đang tải thông tin đợt thu…</p>
                    : campaign ? <p className={styles.muted}>Chỉ có thể ghi nhận khoản thu mới khi đợt đang mở.</p>
                      : null}
              </section>
            </div>
            {!detailError && <PaymentTable key={selectedId} campaign={campaign} rows={activeDetails?.payments}
              onConfirm={payment => changePayment(payment, 'confirm', 'xác nhận')}
              onReject={payment => changePayment(payment, 'reject', 'từ chối')}
              onVoid={payment => changePayment(payment, 'void', 'hủy')}
              busy={busy} notice={noticeFor('payment')} />}
            {activeDetails?.billingItems.length > 0 && <MonthlyItems items={activeDetails.billingItems} />}
          </div>
        )}
    </main>
  );
}
