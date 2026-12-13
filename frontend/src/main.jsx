import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './app.jsx'
import ContributionPage from './contributionReport.jsx'
import CampaignPage from './campaigns.jsx'
import FeeTypePage from './feeTypes.jsx'
import MandatoryFeeReportPage from './mandatoryFeeReport.jsx'
import { campaignPage, feeTypePage, mandatoryFeePage, reportPage } from './adminRoutes.js'

const path = window.location.pathname.replace(/\/$/, '')
const Page = {
  [campaignPage]: CampaignPage,
  [feeTypePage]: FeeTypePage,
  [reportPage]: ContributionPage,
  [mandatoryFeePage]: MandatoryFeeReportPage,
}[path] ?? App

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <Page />
  </StrictMode>,
)
