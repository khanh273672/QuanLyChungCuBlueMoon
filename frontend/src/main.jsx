import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './app.jsx'
import ContributionPage from './contributionReport.jsx'
import CampaignPage from './campaigns.jsx'
import FeeTypePage from './feeTypes.jsx'
import { campaignPage, feeTypePage, reportPage } from './adminRoutes.js'

const path = window.location.pathname.replace(/\/$/, '')
const Page = {
  [campaignPage]: CampaignPage,
  [feeTypePage]: FeeTypePage,
  [reportPage]: ContributionPage,
}[path] ?? App

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <Page />
  </StrictMode>,
)
