import styles from './campaigns.module.css';

export default function Feedback({ notice }) {
  if (!notice) return null;
  return (
    <p className={notice.error ? styles.alert : styles.success} role={notice.error ? 'alert' : 'status'}>
      {notice.message}
    </p>
  );
}
