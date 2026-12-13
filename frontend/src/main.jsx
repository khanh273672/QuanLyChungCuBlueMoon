import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './app.jsx'
import ContributionPage from './contributionReport.jsx'
import CampaignPage from './campaigns.jsx'
import FeeTypePage from './feeTypes.jsx'
import MandatoryFeeReportPage from './mandatoryFeeReport.jsx'
import ResidentLinksPage from './residentLinks.jsx'
import ResidentFeesPage from './residentFees.jsx'
import AccountPage from './account.jsx'
import { ApartmentsPage, ResidentsPage } from './directory.jsx'
import { accountPage, apartmentsPage, campaignPage, feeTypePage, mandatoryFeePage, reportPage, residentFeesPage, residentLinksPage, residentsPage } from './adminRoutes.js'

const path = window.location.pathname.replace(/\/$/, '')
const Page = {
  [campaignPage]: CampaignPage,
  [feeTypePage]: FeeTypePage,
  [reportPage]: ContributionPage,
  [mandatoryFeePage]: MandatoryFeeReportPage,
  [residentLinksPage]: ResidentLinksPage,
  [apartmentsPage]: ApartmentsPage,
  [residentsPage]: ResidentsPage,
  [residentFeesPage]: ResidentFeesPage,
  [accountPage]: AccountPage,
}[path] ?? App

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <Page />
  </StrictMode>,
)
