import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import HealthPage from './HealthPage.jsx'
import './styles.css'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <HealthPage />
  </StrictMode>,
)
