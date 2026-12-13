export const campaignPage = '/admin/fee-campaigns';
export const reportPage = '/admin/contribution-reports';

export function loginFor(path) {
  return '/login?' + new URLSearchParams({ next: path });
}
