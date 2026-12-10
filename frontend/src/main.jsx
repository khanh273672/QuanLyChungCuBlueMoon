import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './app.jsx'
import ContributionPage from './contributionReport.jsx'

const isContributionReport = /^\/admin\/contribution-reports\/?$/.test(window.location.pathname)

createRoot(document.getElementById('root')).render(
  <StrictMode>
    {isContributionReport ? <ContributionPage /> : <App />}
  </StrictMode>,
)
