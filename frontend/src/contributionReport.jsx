import React, { useEffect, useState } from 'react';
import styles from './report.module.css';

const endpoint = '/api/admin/contribution-reports';

async function getReport(path, authorization, { signal, params } = {}) {
  const response = await fetch(path + (params ? '?' + new URLSearchParams(params) : ''), {
    headers: { Authorization: authorization },
    credentials: 'omit',
    cache: 'no-store',
    signal,
  });
  if (!response.ok) {
    const error = new Error('Không tải được báo cáo');
    error.status = response.status;
    throw error;
  }
  return response.json();
}
const money = new Intl.NumberFormat('vi-VN', {
  style: 'currency', currency: 'VND', maximumFractionDigits: 0,
});
const amount = value => money.format(window.BigInt(value));
const dateLabel = value => value.slice(0, 10).split('-').reverse().join('/');

function Metric({ label, value }) {
  return (
    <div className={styles.metric}>
      <div><p>{label}</p><strong>{value}</strong></div>
    </div>
  );
}

function ReportTable({ report }) {
  const [query, setQuery] = useState('');
  const search = query.trim().toLowerCase();
  const rows = report.apartments.filter(row =>
    row.apartmentCode.toLowerCase().includes(search)
  );

  return (
    <section className={styles.details}>
      <div className={styles.tableHeading}>
        <h2>Chi tiết theo căn hộ</h2>
        {report.apartmentCount > 0 && (
          <label className={styles.search}>
            <input type="search" aria-label="Tìm mã căn hộ" placeholder="Tìm mã căn hộ"
              value={query} onChange={event => setQuery(event.target.value)} />
          </label>
        )}
      </div>
      {rows.length === 0 ? (
        <p className={styles.message}>
          {report.apartmentCount === 0
            ? 'Chưa có khoản đóng góp đã xác nhận trong khoảng thời gian này.'
            : 'Không tìm thấy căn hộ phù hợp.'}
        </p>
      ) : (
        <div className={styles.scroll}>
          <table>
            <thead>
              <tr>
                <th scope="col">Căn hộ</th>
                <th scope="col">Số lần đóng</th>
                <th scope="col">Lần đóng gần nhất</th>
                <th scope="col">Tỷ trọng</th>
                <th scope="col">Đã đóng</th>
              </tr>
            </thead>
            <tbody>
              {rows.map(row => {
                const share = Number(row.amount) / Number(report.totalReceived) * 100;
                return (
                  <tr key={row.apartmentCode}>
                    <th scope="row">{row.apartmentCode}</th>
                    <td>{row.paymentCount}</td>
                    <td>{dateLabel(row.lastPaidAt)}</td>
                    <td>
                      <div className={styles.share}>
                        <div aria-hidden="true"><span style={{ width: share + '%' }} /></div>
                        {share.toLocaleString('vi-VN', { maximumFractionDigits: 1 })}%
                      </div>
                    </td>
                    <td>{amount(row.amount)}</td>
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

function ContributionReport({ authorization }) {
  const [campaigns, setCampaigns] = useState(null);
  const [campaignId, setCampaignId] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);
  const invalidDates = from && to && from > to;
  const campaign = campaigns?.find(item => String(item.id) === campaignId);

  function showError(err) {
    if (err.name === 'AbortError') return;
    const status = err.status;
    if (status === 401 || status === 403) {
      setError('Cần đăng nhập bằng tài khoản Ban quản trị để xem báo cáo.');
    } else if (status === 400) {
      setError('Vui lòng kiểm tra lại khoảng ngày thực thu.');
    } else {
      setError('Không tải được dữ liệu đóng góp. Vui lòng thử lại.');
    }
  }

  useEffect(() => {
    const request = new AbortController();
    setError('');
    setReport(null);
    setCampaigns(null);
    getReport(endpoint + '/campaigns', authorization, { signal: request.signal })
      .then(data => {
        if (request.signal.aborted) return;
        setCampaigns(data);
        setCampaignId(current => data.some(item => String(item.id) === current)
          ? current : String(data[0]?.id ?? ''));
      })
      .catch(showError);
    return () => request.abort();
  }, [authorization, refresh]);

  useEffect(() => {
    setReport(null);
    if (!campaign || invalidDates) return;
    setError('');
    const request = new AbortController();
    const params = new URLSearchParams();
    if (from) params.set('from', from);
    if (to) params.set('to', to);
    getReport(endpoint + '/' + campaign.id, authorization, { signal: request.signal, params }).then(data => {
      if (!request.signal.aborted) setReport(data);
    }).catch(showError);
    return () => request.abort();
  }, [authorization, campaign, from, to, invalidDates]);

  function selectCampaign(event) {
    setCampaignId(event.target.value);
    setFrom('');
    setTo('');
  }

  return (
    <div>
      <div className={styles.filters}>
        <label>Đợt đóng góp
          <select value={campaignId} onChange={selectCampaign} disabled={!campaigns?.length}>
            {!campaigns?.length && <option value="">Chọn đợt đóng góp</option>}
            {campaigns?.map(item => (
              <option key={item.id} value={item.id}>{item.name} · {item.startDate.slice(0, 4)}</option>
            ))}
          </select>
        </label>
        <label>Từ ngày
          <input type="date" min="1000-01-01" max="9999-12-31"
            value={from} onInput={event => setFrom(event.currentTarget.value)} />
        </label>
        <label>Đến ngày
          <input type="date" min="1000-01-01" max="9999-12-31"
            value={to} onInput={event => setTo(event.currentTarget.value)} />
        </label>
        <button type="button" onClick={() => setRefresh(n => n + 1)}>
          Làm mới
        </button>
      </div>
      <div className={styles.context}>
        {campaign && <span>Đợt thu từ {dateLabel(campaign.startDate)}
          {campaign.endDate && ' đến ' + dateLabel(campaign.endDate)}</span>}
        {(from || to) && (
          <button type="button" onClick={() => { setFrom(''); setTo(''); }}>Xóa lọc ngày</button>
        )}
      </div>
      {invalidDates ? (
        <p className={styles.message} role="alert">Ngày bắt đầu phải trước hoặc trùng ngày kết thúc.</p>
      ) : error ? (
        <p className={styles.message} role="alert">{error}</p>
      ) : campaigns?.length === 0 ? (
        <p className={styles.message}>Chưa có đợt đóng góp tự nguyện.</p>
      ) : !report ? (
        <p className={styles.message} role="status">Đang tải báo cáo…</p>
      ) : (
        <>
          <div className={styles.summary} aria-live="polite">
            <Metric label="Tổng tiền đã thu"
              value={amount(report.totalReceived)} />
            <Metric label="Căn hộ tham gia"
              value={report.apartmentCount} />
            <Metric label="Lần đóng đã xác nhận"
              value={report.paymentCount} />
          </div>
          <ReportTable report={report} />
        </>
      )}
    </div>
  );
}


export default function ContributionPage() {
  const [authorization, setAuthorization] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function signIn(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    const username = data.get('username').trim();
    const bytes = new TextEncoder().encode(username + ':' + data.get('password'));
    const basic = 'Basic ' + btoa(Array.from(bytes, byte => String.fromCharCode(byte)).join(''));
    setBusy(true);
    setError('');
    try {
      await getReport(endpoint + '/campaigns', basic);
      setAuthorization(basic);
    } catch (requestError) {
      setError(requestError.status === 401 || requestError.status === 403
        ? 'Thông tin đăng nhập không hợp lệ hoặc tài khoản chưa có quyền quản trị.'
        : 'Không kết nối được dữ liệu báo cáo. Vui lòng thử lại.');
    } finally {
      form.reset();
      setBusy(false);
    }
  }

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <div>
          <a href="/">BlueMoon</a>
          <h1>Thống kê đóng góp</h1>
        </div>
        {authorization && <button type="button" onClick={() => setAuthorization('')}>Đăng xuất</button>}
      </header>
      {authorization ? <ContributionReport authorization={authorization} /> : (
        <form className={styles.signIn} onSubmit={signIn}>
          <h2>Đăng nhập quản trị</h2>
          <label>Tên đăng nhập
            <input name="username" autoComplete="username" maxLength={64} required />
          </label>
          <label>Mật khẩu
            <input name="password" type="password" autoComplete="current-password" maxLength={255} required />
          </label>
          {error && <p role="alert">{error}</p>}
          <button type="submit" disabled={busy}>{busy ? 'Đang kiểm tra…' : 'Xem báo cáo'}</button>
        </form>
      )}
    </main>
  );
}
