import styles from './report.module.css';

const money = new Intl.NumberFormat('vi-VN', {
  style: 'currency', currency: 'VND', maximumFractionDigits: 0,
});

export function formatReportAmount(value) {
  return money.format(BigInt(value));
}

export function reportDateLabel(value) {
  return value.slice(0, 10).split('-').reverse().join('/');
}

export function ReportMetric({ label, value }) {
  return (
    <div className={styles.metric}>
      <div><p>{label}</p><strong>{value}</strong></div>
    </div>
  );
}
