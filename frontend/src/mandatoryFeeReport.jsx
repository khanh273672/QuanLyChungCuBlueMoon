import { useEffect, useState } from 'react';
import AdminHeader from './AdminHeader.jsx';
import { campaignPage, mandatoryFeePage } from './adminRoutes.js';
import { campaignRequest } from './campaignApi.js';
import { formatReportAmount, reportDateLabel, ReportMetric } from './reportPresentation.jsx';
import styles from './report.module.css';

const endpoint = '/api/admin/mandatory-fee-reports';
const statusLabel = { OPEN: 'Đang mở', CLOSED: 'Đã đóng', DRAFT: 'Bản nháp' };

function ApartmentBalances({ apartments }) {
  if (!apartments.length) {
    return <p className={styles.message}>Đợt này chưa có khoản phải thu theo căn hộ.</p>;
  }

  return (
    <section className={styles.details} aria-labelledby="mandatory-fee-breakdown">
      <div className={styles.tableHeading}><h2 id="mandatory-fee-breakdown">Chi tiết theo căn hộ</h2></div>
      <div className={`${styles.scroll} ${styles.balanceScroll}`}>
        <table>
          <thead>
            <tr>
              <th scope="col">Căn hộ</th>
              <th scope="col">Phải thu</th>
              <th scope="col">Đã thu</th>
              <th scope="col">Còn phải thu</th>
            </tr>
          </thead>
          <tbody>
            {apartments.map(apartment => (
              <tr key={apartment.apartmentCode}>
                <th scope="row">{apartment.apartmentCode}</th>
                <td>{formatReportAmount(apartment.due)}</td>
                <td>{formatReportAmount(apartment.received)}</td>
                <td>{formatReportAmount(apartment.outstanding)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

export default function MandatoryFeeReportPage() {
  const [catalog, setCatalog] = useState(null);
  const [campaignId, setCampaignId] = useState(() => new URLSearchParams(window.location.search).get('campaignId') ?? '');
  const [reportResult, setReportResult] = useState(null);
  const [refresh, setRefresh] = useState(0);
  const campaigns = catalog?.campaigns ?? [];
  const campaign = campaigns.find(item => String(item.id) === campaignId);
  const selectedCampaignId = campaign?.id;
  const current = reportResult?.campaignId === campaignId && reportResult.refresh === refresh ? reportResult : null;
  const error = catalog?.error || current?.error;
  const report = current?.report;
  const hasOverpayment = report?.apartments.some(apartment => BigInt(apartment.received) > BigInt(apartment.due));

  useEffect(() => {
    const request = new AbortController();
    campaignRequest(endpoint + '/campaigns', { signal: request.signal })
      .then(items => {
        if (request.signal.aborted) return;
        setCatalog({ campaigns: items });
        setCampaignId(selected => items.some(item => String(item.id) === selected)
          ? selected : String(items[0]?.id ?? ''));
      })
      .catch(failure => {
        if (!request.signal.aborted) setCatalog({ error: failure.message });
      });
    return () => request.abort();
  }, [refresh]);

  useEffect(() => {
    if (selectedCampaignId == null) return;
    const request = new AbortController();
    campaignRequest(endpoint + '/' + selectedCampaignId, { signal: request.signal })
      .then(data => {
        if (!request.signal.aborted) setReportResult({ campaignId, refresh, report: data });
      })
      .catch(failure => {
        if (!request.signal.aborted) setReportResult({ campaignId, refresh, error: failure.message });
      });
    return () => request.abort();
  }, [selectedCampaignId, campaignId, refresh]);

  function selectCampaign(id) {
    setReportResult(null);
    setCampaignId(id);
    window.history.replaceState(null, '', mandatoryFeePage + '?' + new URLSearchParams({ campaignId: id }));
  }

  return (
    <main className={styles.page}>
      <AdminHeader title="Thống kê phí bắt buộc" current={mandatoryFeePage} />
      <div className={`${styles.filters} ${styles.campaignFilters}`}>
        <label>
          Đợt thu
          <select value={campaignId} onChange={event => selectCampaign(event.target.value)} disabled={!campaigns.length}>
            {!campaigns.length && <option value="">Chọn đợt thu</option>}
            {campaigns.map(item => (
              <option key={item.id} value={item.id}>{item.name} · {item.feeTypeName} · {reportDateLabel(item.startDate)}</option>
            ))}
          </select>
        </label>
        <button type="button" onClick={() => setRefresh(value => value + 1)}>Làm mới</button>
      </div>
      {campaign && (
        <div className={styles.context}>
          <span>{statusLabel[campaign.status]} · Từ {reportDateLabel(campaign.startDate)}
            {campaign.endDate && ' đến ' + reportDateLabel(campaign.endDate)}</span>
          <a href={campaignPage + '?' + new URLSearchParams({ campaignId })}>Mở đợt thu</a>
        </div>
      )}
      {error ? <p className={styles.message} role="alert">{error}</p>
        : catalog && campaigns.length === 0 ? <p className={styles.message}>Chưa có đợt phí bắt buộc.</p>
          : !report ? <p className={styles.message} role="status">Đang tải báo cáo…</p>
            : (
              <>
                <div className={styles.summary} aria-live="polite">
                  <ReportMetric label="Tổng phải thu" value={formatReportAmount(report.totalDue)} />
                  <ReportMetric label="Đã thu" value={formatReportAmount(report.totalReceived)} />
                  <ReportMetric label="Còn phải thu" value={formatReportAmount(report.totalOutstanding)} />
                </div>
                {hasOverpayment && <p className={styles.balanceNote}>Tiền đóng vượt của một căn không bù số còn thiếu của căn khác.</p>}
                <ApartmentBalances apartments={report.apartments} />
              </>
            )}
    </main>
  );
}
