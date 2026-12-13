import { useState } from 'react';
import Feedback from './Feedback.jsx';
import { reportDateLabel } from './reportPresentation.jsx';
import styles from './campaigns.module.css';

const statusLabels = { OPEN: 'Đang mở', CLOSED: 'Đã đóng', DRAFT: 'Bản nháp' };

function EditCampaignForm({ campaign, dueDate, fixedPeriod, onSave, onCancel, busy }) {
  const [changeDueDate, setChangeDueDate] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const body = {
      name: fields.get('name').trim(),
      startDate: fixedPeriod ? campaign.startDate : fields.get('startDate'),
      endDate: fixedPeriod ? campaign.endDate : fields.get('endDate') || null,
    };
    if (changeDueDate) body.dueDateUpdate = { date: fields.get('dueDate') || null };
    await onSave(body);
  }

  return (
    <form className={styles.form} aria-label="Sửa thông tin đợt thu" onSubmit={submit}>
      <label>Tên đợt thu <input name="name" required maxLength={180} defaultValue={campaign.name} /></label>
      {!fixedPeriod && <div className={styles.fields}>
        <label>Ngày bắt đầu <input type="date" name="startDate" defaultValue={campaign.startDate} required /></label>
        <label>Ngày kết thúc <input type="date" name="endDate" defaultValue={campaign.endDate ?? ''} /></label>
      </div>}
      {campaign.mandatory && (
        <>
          <label className={styles.checkOption}>
            <input type="checkbox" checked={changeDueDate}
              onChange={event => setChangeDueDate(event.target.checked)} />
            Cập nhật hạn đóng cho các căn trong đợt
          </label>
          {changeDueDate && (
            <label>
              Hạn đóng mới
              <input type="date" name="dueDate" min={fixedPeriod ? campaign.startDate : undefined} defaultValue={dueDate ?? ''} />
              <span className={styles.hint}>Để trống để bỏ hạn đóng.</span>
            </label>
          )}
        </>
      )}
      <div className={styles.formActions}>
        <button className={styles.primary} type="submit" disabled={busy}>Lưu thay đổi</button>
        <button className={styles.secondary} type="button" onClick={onCancel} disabled={busy}>Hủy</button>
      </div>
    </form>
  );
}

export default function CampaignControls({ campaign, charges, fixedPeriod, onEdit, onClose, busy, notice }) {
  const [action, setAction] = useState(null);
  const dueDates = new Set(charges?.map(charge => charge.dueDate ?? null));
  const dueDate = dueDates.size === 1 ? dueDates.values().next().value : null;

  async function save(body) {
    if (await onEdit(body)) setAction(null);
  }

  async function close() {
    if (await onClose()) setAction(null);
  }

  return (
    <div className={styles.campaignControls}>
      <p className={styles.campaignInfo}>
        <span>{campaign.feeTypeName}</span>
        <span className={styles.badge} data-status={campaign.status}>{statusLabels[campaign.status]}</span>
      </p>
      <p className={styles.muted}>
        Từ {reportDateLabel(campaign.startDate)}{campaign.endDate && ` đến ${reportDateLabel(campaign.endDate)}`}
      </p>
      {dueDates.size > 1 && <p className={styles.muted}>Hạn đóng khác nhau theo căn.</p>}
      {dueDate && <p className={styles.muted}>Hạn đóng {reportDateLabel(dueDate)}</p>}
      <Feedback notice={notice} />
      {campaign.status === 'OPEN' && (
        action === 'edit' ? (
          <EditCampaignForm campaign={campaign} dueDate={dueDate} fixedPeriod={fixedPeriod}
            onSave={save} onCancel={() => setAction(null)} busy={busy} />
        ) : action === 'close' ? (
          <div className={styles.form}>
            <p className={styles.hint}>Sau khi đóng, đợt sẽ ngừng nhận khoản nộp mới. Ban quản trị vẫn có thể xác nhận khoản đang chờ.</p>
            <div className={styles.formActions}>
              <button className={styles.primary} type="button" disabled={busy} onClick={close}>Xác nhận đóng đợt</button>
              <button className={styles.secondary} type="button" disabled={busy} onClick={() => setAction(null)}>Quay lại</button>
            </div>
          </div>
        ) : (
          <div className={styles.formActions}>
            <button className={styles.secondary} type="button" disabled={busy || (campaign.mandatory && !charges)}
              onClick={() => setAction('edit')}>Sửa thông tin</button>
            <button className={styles.secondary} type="button" disabled={busy}
              onClick={() => setAction('close')}>Đóng đợt thu</button>
          </div>
        )
      )}
    </div>
  );
}
