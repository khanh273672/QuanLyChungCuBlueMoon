import { useEffect, useState } from 'react';
import Feedback from './Feedback.jsx';
import { campaignRequest } from './campaignApi.js';
import { formatReportAmount as amount, reportDateLabel } from './reportPresentation.jsx';
import { logout } from './session.js';
import styles from './campaigns.module.css';
import layout from './report.module.css';

const endpoint = '/api/resident/fees';
const paymentStatus = { PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', VOID: 'Đã từ chối' };

function Charges({ charges, onPay }) {
  if (!charges.length) return <p className={styles.muted}>Căn hộ chưa có khoản phí bắt buộc được giao.</p>;
  return (
    <div className={styles.tableWrap}>
      <table>
        <thead>
          <tr>
            <th scope="col">Đợt thu</th><th scope="col">Phải nộp</th><th scope="col">Đã thu</th>
            <th scope="col">Chờ xác nhận</th><th scope="col">Còn phải nộp</th><th scope="col">Thao tác</th>
          </tr>
        </thead>
        <tbody>
          {charges.map(charge => (
            <tr key={charge.id}>
              <th scope="row">
                {charge.campaign}
                {charge.dueDate && <span className={styles.category}>Hạn {reportDateLabel(charge.dueDate)}</span>}
              </th>
              <td className={styles.money}>{amount(charge.due)}</td>
              <td className={styles.money}>{amount(charge.received)}</td>
              <td className={styles.money}>{amount(charge.pending)}</td>
              <td className={styles.money}>{amount(charge.outstanding)}</td>
              <td>
                {charge.status === 'OPEN' && BigInt(charge.available) > 0n
                  ? <button type="button" className={styles.secondary} onClick={() => onPay(charge.id)}>Nộp phí</button>
                  : <span className={styles.badge}>{BigInt(charge.outstanding) === 0n
                    ? 'Đã nộp đủ' : charge.status !== 'OPEN' ? 'Đã đóng đợt' : 'Chờ xác nhận'}</span>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function PaymentForm({ charge, onCancel, onSent }) {
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  async function submit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const submittedAmount = fields.get('amount');
    const transactionRef = fields.get('transactionRef').trim();
    if (BigInt(submittedAmount) < 1n || BigInt(submittedAmount) > BigInt(charge.available)) {
      setNotice({ error: true, message: `Số tiền phải từ 1 ₫ đến ${amount(charge.available)}.` });
      return;
    }
    if (!transactionRef) {
      setNotice({ error: true, message: 'Hãy nhập mã giao dịch chuyển khoản.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const receipt = await campaignRequest(`${endpoint}/${charge.id}/payments`, {
        method: 'POST', body: { amount: submittedAmount, transactionRef },
      });
      onSent(receipt);
    } catch (error) {
      setNotice({ error: true, message: error.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className={`${styles.card} ${styles.narrowCard}`} aria-labelledby="resident-payment-form">
      <h2 id="resident-payment-form">Nộp phí · {charge.campaign}</h2>
      <p className={styles.muted}>Chuyển khoản theo thông tin Ban quản trị cung cấp, rồi nhập mã giao dịch để gửi đối chiếu.</p>
      <form className={styles.form} onSubmit={submit}>
        <label>
          Số tiền (đồng)
          <input name="amount" inputMode="numeric" pattern="[0-9]{1,18}" defaultValue={charge.available} required />
          <span className={styles.hint}>Có thể gửi tối đa {amount(charge.available)}.</span>
        </label>
        <label>
          Mã giao dịch chuyển khoản
          <input name="transactionRef" maxLength={120} required />
        </label>
        <Feedback notice={notice} />
        <div className={styles.formActions}>
          <button type="submit" className={styles.primary} disabled={busy}>Gửi để xác nhận</button>
          <button type="button" className={styles.secondary} onClick={onCancel} disabled={busy}>Hủy</button>
        </div>
      </form>
    </section>
  );
}

function Receipts({ receipts }) {
  return (
    <section className={styles.card} aria-labelledby="resident-receipts">
      <h2 id="resident-receipts">Khoản nộp đã gửi</h2>
      {!receipts.length ? <p className={styles.muted}>Bạn chưa gửi khoản nộp nào.</p> : (
        <div className={styles.tableWrap}>
          <table>
            <thead>
              <tr><th scope="col">Biên nhận</th><th scope="col">Đợt thu</th>
                <th scope="col">Số tiền</th><th scope="col">Trạng thái</th></tr>
            </thead>
            <tbody>
              {receipts.map(receipt => (
                <tr key={receipt.receiptNo}>
                  <th scope="row" className={styles.receipt}>{receipt.receiptNo}</th>
                  <td>{receipt.campaign}</td>
                  <td className={styles.money}>{amount(receipt.amount)}</td>
                  <td><span className={styles.badge} data-status={receipt.status}>{paymentStatus[receipt.status]}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function ResidentFeesPage() {
  const [data, setData] = useState(null);
  const [version, setVersion] = useState(0);
  const [chargeId, setChargeId] = useState(null);
  const [reportedNotice, setReportedNotice] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [leaving, setLeaving] = useState(false);
  const [logoutError, setLogoutError] = useState('');
  const selected = data?.charges.find(charge => charge.id === chargeId);

  useEffect(() => {
    const request = new AbortController();
    campaignRequest(endpoint, { signal: request.signal }).then(result => {
      if (request.signal.aborted) return;
      setData(result);
      setLoadError('');
    }).catch(error => {
      if (!request.signal.aborted) setLoadError(error.message);
    });
    return () => request.abort();
  }, [version]);

  async function signOut() {
    setLeaving(true);
    setLogoutError('');
    try {
      await logout();
      window.location.replace('/login');
    } catch (error) {
      setLogoutError(error.message);
      setLeaving(false);
    }
  }

  function sent(receipt) {
    setChargeId(null);
    setReportedNotice(`Đã gửi khoản nộp ${amount(receipt.amount)}. Xem trạng thái trong danh sách khoản nộp đã gửi.`);
    setVersion(current => current + 1);
  }

  return (
    <main className={layout.page}>
      <header className={styles.header}>
        <div className={`${styles.headerBar} ${styles.residentHeader}`}>
          <span className={styles.brand}>BlueMoon</span>
          <button className={styles.secondary} type="button" disabled={leaving} onClick={signOut}>Đăng xuất</button>
        </div>
        {logoutError && <Feedback notice={{ error: true, message: logoutError }} />}
        <h1>{data?.apartmentCode ? `Phí căn hộ ${data.apartmentCode}` : 'Phí căn hộ'}</h1>
      </header>
      <div className={styles.workspace}>
        <section className={styles.card} aria-labelledby="resident-charges">
          <div className={styles.cardHeading}>
            <h2 id="resident-charges">Các khoản phí bắt buộc</h2>
            <button type="button" className={styles.secondary} onClick={() => setVersion(current => current + 1)}>Làm mới</button>
          </div>
          {loadError && <Feedback notice={{ error: true, message: loadError }} />}
          <Feedback notice={reportedNotice && { message: reportedNotice }} />
          {!data ? (!loadError && <p className={styles.muted} role="status">Đang tải các khoản phí…</p>)
            : data.apartmentCode ? <Charges charges={data.charges} onPay={setChargeId} />
              : <p className={styles.muted}>Tài khoản <strong>{data.username}</strong> chưa được liên kết với căn hộ. Vui lòng liên hệ Ban quản trị.</p>}
        </section>
        {selected && <PaymentForm key={selected.id} charge={selected} onCancel={() => setChargeId(null)} onSent={sent} />}
        {data?.apartmentCode && <Receipts receipts={data.receipts} />}
      </div>
    </main>
  );
}
