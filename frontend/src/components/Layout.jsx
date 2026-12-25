import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { espaceDuRole, useAuth } from '../auth/AuthContext.jsx'
import { LIBELLES_ROLE } from './ui.jsx'

const NAVIGATION = {
  ADMIN: [
    { to: '/admin', label: 'Entreprises', end: true },
    { to: '/admin/demandes', label: 'Demandes' },
    { to: '/admin/supervision', label: 'Supervision' },
    { to: '/admin/referentiels', label: 'Référentiels' },
    { to: '/admin/audit', label: "Journal d'audit" },
  ],
  CHARGEUR: [
    { to: '/chargeur', label: 'Mon espace', end: true },
    { to: '/chargeur/demandes/nouvelle', label: 'Nouvelle demande' },
    { to: '/chargeur/demandes', label: 'Mes demandes', end: true },
    { to: '/chargeur/missions', label: 'Suivi' },
    { to: '/chargeur/evaluations', label: 'Évaluations' },
  ],
  TRANSPORTEUR: [
    { to: '/transporteur', label: 'Mon espace', end: true },
    { to: '/transporteur/demandes', label: 'Demandes compatibles' },
    { to: '/transporteur/offres', label: 'Mes offres' },
    { to: '/transporteur/missions', label: 'Missions' },
    { to: '/transporteur/camions', label: 'Camions' },
    { to: '/transporteur/chauffeurs', label: 'Chauffeurs' },
    { to: '/transporteur/disponibilites', label: 'Disponibilités' },
  ],
}

export default function Layout() {
  const { utilisateur, deconnecter } = useAuth()
  const navigate = useNavigate()

  async function surDeconnexion() {
    await deconnecter() // le message « Vous êtes déconnecté. » est porté par le contexte d'authentification
    navigate('/connexion', { replace: true })
  }

  return (
    <div className="app">
      <header className="entete">
        <Link to={utilisateur ? espaceDuRole(utilisateur.role) : '/'} className="logo">
          <span aria-hidden="true">🚚</span> FretOptim
        </Link>
        {utilisateur && (
          <nav className="nav" aria-label="Navigation principale">
            {(NAVIGATION[utilisateur.role] ?? []).map((lien) => (
              <NavLink key={lien.to} to={lien.to} end={lien.end}>
                {lien.label}
              </NavLink>
            ))}
          </nav>
        )}
        <div className="entete-droite">
          {utilisateur ? (
            <>
              <span className="utilisateur">
                {utilisateur.nomComplet}
                <span className="role">{LIBELLES_ROLE[utilisateur.role]}</span>
              </span>
              <button type="button" className="bouton bouton-secondaire" onClick={surDeconnexion}>
                Se déconnecter
              </button>
            </>
          ) : (
            <>
              <Link to="/connexion" className="bouton bouton-secondaire">Connexion</Link>
              <Link to="/inscription" className="bouton">Inscription</Link>
            </>
          )}
        </div>
      </header>
      <main className="contenu">
        <Outlet />
      </main>
    </div>
  )
}
