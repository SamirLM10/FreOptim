import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext.jsx'
import Layout from './components/Layout.jsx'
import RouteProtegee from './components/RouteProtegee.jsx'
import Accueil from './pages/Accueil.jsx'
import Connexion from './pages/Connexion.jsx'
import Inscription from './pages/Inscription.jsx'
import EspaceEntreprise from './pages/EspaceEntreprise.jsx'
import AdminEntreprises from './pages/AdminEntreprises.jsx'
import AdminAudit from './pages/AdminAudit.jsx'
import AdminReferentiels from './pages/AdminReferentiels.jsx'
import Camions from './pages/transporteur/Camions.jsx'
import MesDemandes from './pages/chargeur/MesDemandes.jsx'
import FormulaireDemande from './pages/chargeur/FormulaireDemande.jsx'
import AdminDemandes from './pages/AdminDemandes.jsx'
import Missions from './pages/Missions.jsx'
import MissionDetail from './pages/MissionDetail.jsx'
import MesEvaluations from './pages/MesEvaluations.jsx'
import DemandesCompatibles from './pages/transporteur/DemandesCompatibles.jsx'
import MesOffres from './pages/transporteur/MesOffres.jsx'
import Chauffeurs from './pages/transporteur/Chauffeurs.jsx'
import Disponibilites from './pages/transporteur/Disponibilites.jsx'
import { AccesInterdit, PageIntrouvable } from './pages/Erreurs.jsx'
import HealthPage from './HealthPage.jsx'
import './styles.css'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<Accueil />} />
            <Route path="/connexion" element={<Connexion />} />
            <Route path="/inscription" element={<Inscription />} />
            <Route path="/chargeur" element={
              <RouteProtegee roles={['CHARGEUR']}><EspaceEntreprise role="CHARGEUR" /></RouteProtegee>} />
            <Route path="/transporteur" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><EspaceEntreprise role="TRANSPORTEUR" /></RouteProtegee>} />
            <Route path="/chargeur/demandes" element={
              <RouteProtegee roles={['CHARGEUR']}><MesDemandes /></RouteProtegee>} />
            <Route path="/chargeur/demandes/nouvelle" element={
              <RouteProtegee roles={['CHARGEUR']}><FormulaireDemande /></RouteProtegee>} />
            <Route path="/chargeur/demandes/:id/modifier" element={
              <RouteProtegee roles={['CHARGEUR']}><FormulaireDemande /></RouteProtegee>} />
            <Route path="/chargeur/missions" element={
              <RouteProtegee roles={['CHARGEUR']}><Missions /></RouteProtegee>} />
            <Route path="/transporteur/missions" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><Missions /></RouteProtegee>} />
            <Route path="/missions/:id" element={
              <RouteProtegee roles={['CHARGEUR', 'TRANSPORTEUR', 'ADMIN']}><MissionDetail /></RouteProtegee>} />
            <Route path="/chargeur/evaluations" element={
              <RouteProtegee roles={['CHARGEUR']}><MesEvaluations /></RouteProtegee>} />
            <Route path="/transporteur/evaluations" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><MesEvaluations /></RouteProtegee>} />
            <Route path="/transporteur/demandes" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><DemandesCompatibles /></RouteProtegee>} />
            <Route path="/transporteur/offres" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><MesOffres /></RouteProtegee>} />
            <Route path="/admin/demandes" element={
              <RouteProtegee roles={['ADMIN']}><AdminDemandes /></RouteProtegee>} />
            <Route path="/transporteur/camions" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><Camions /></RouteProtegee>} />
            <Route path="/transporteur/chauffeurs" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><Chauffeurs /></RouteProtegee>} />
            <Route path="/transporteur/disponibilites" element={
              <RouteProtegee roles={['TRANSPORTEUR']}><Disponibilites /></RouteProtegee>} />
            <Route path="/admin" element={
              <RouteProtegee roles={['ADMIN']}><AdminEntreprises /></RouteProtegee>} />
            <Route path="/admin/referentiels" element={
              <RouteProtegee roles={['ADMIN']}><AdminReferentiels /></RouteProtegee>} />
            <Route path="/admin/types-pieces" element={<Navigate to="/admin/referentiels?onglet=pieces" replace />} />
            <Route path="/admin/audit" element={
              <RouteProtegee roles={['ADMIN']}><AdminAudit /></RouteProtegee>} />
            <Route path="/acces-interdit" element={<AccesInterdit />} />
            <Route path="/sante" element={<HealthPage />} />
            <Route path="*" element={<PageIntrouvable />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  </StrictMode>,
)
