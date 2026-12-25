import { Link, Navigate } from 'react-router-dom'
import { espaceDuRole, useAuth } from '../auth/AuthContext.jsx'

export default function Accueil() {
  const { utilisateur } = useAuth()
  if (utilisateur) return <Navigate to={espaceDuRole(utilisateur.role)} replace />

  return (
    <section className="accueil">
      <h1>Le fret routier, sans trajets à vide.</h1>
      <p className="accroche">
        FretOptim met en relation les <strong>chargeurs</strong> qui ont des marchandises à transporter et les{' '}
        <strong>transporteurs</strong> qui disposent de camions.
      </p>
      <div className="actions">
        <Link to="/inscription" className="bouton">Inscrire mon entreprise</Link>
        <Link to="/connexion" className="bouton bouton-secondaire">Se connecter</Link>
      </div>
      <div className="cartes-3">
        <article className="carte">
          <h2>1. Inscription</h2>
          <p>Chargeur ou transporteur, vous inscrivez votre entreprise. Un administrateur vérifie et valide le compte.</p>
        </article>
        <article className="carte">
          <h2>2. Mise en relation</h2>
          <p>Les demandes de transport sont rapprochées des camions compatibles, selon des règles claires.</p>
        </article>
        <article className="carte">
          <h2>3. Suivi</h2>
          <p>L'offre acceptée devient une mission suivie jusqu'à la livraison, puis évaluée.</p>
        </article>
      </div>
      <p className="note">Version en cours de construction : les étapes 2 et 3 arrivent dans les prochains lots.</p>
    </section>
  )
}
