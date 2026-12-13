export const campaignPage = '/admin/fee-campaigns';
export const feeTypePage = '/admin/fee-types';
export const reportPage = '/admin/contribution-reports';
export const mandatoryFeePage = '/admin/mandatory-fee-reports';
export const residentLinksPage = '/admin/resident-links';
export const apartmentsPage = '/admin/apartments';
export const residentsPage = '/admin/residents';
export const residenceChangesPage = '/admin/residence-changes';
export const vehiclesPage = '/admin/vehicles';
export const monthlyBillingPage = '/admin/monthly-billing';
export const residentFeesPage = '/resident/fees';
export const accountPage = '/account';

export function loginFor(path) {
  return '/login?' + new URLSearchParams({ next: path });
}

export function campaignForFeeType(id) {
  return campaignPage + '?' + new URLSearchParams({ feeTypeId: id });
}
