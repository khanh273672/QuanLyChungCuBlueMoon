export const campaignPage = '/admin/fee-campaigns';
export const feeTypePage = '/admin/fee-types';
export const reportPage = '/admin/contribution-reports';
export const mandatoryFeePage = '/admin/mandatory-fee-reports';

export function loginFor(path) {
  return '/login?' + new URLSearchParams({ next: path });
}

export function campaignForFeeType(id) {
  return campaignPage + '?' + new URLSearchParams({ feeTypeId: id });
}
