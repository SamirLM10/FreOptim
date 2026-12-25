import { useState } from 'react'
import { useLocation } from 'react-router-dom'
import { api } from '../api/client.js'
import { useAuth } from '../auth/AuthContext.jsx'
import PiecesJustificatives from '../components/PiecesJustificatives.jsx'
import { Alerte, BadgeStatut } from '../components/ui.jsx'

/** Espace simple du chargeur ou du transporteur (lot 1) : profil et statut de validation de l'entreprise. */
export default function EspaceEntreprise({ role }) {
  const { utilisateur, rafraichir } = useAuth()
  const location = useLocation()
  const [actualisation, setActualisation] = useState(false)
  const [erreur, setErreur] = useState(null)
  const [message, setMessage] = useState(null)
  const entreprise = utilisateur.entreprise

  const titre = role === 'CHARGEUR' ? 'Espace chargeur' : 'Espace transporteur'
  const actionBloquee = role === 'CHARGEUR' ? 'publier une demande de transport' : 'envoyer une offre'
  const prochainement = role === 'CHARGEUR'
    ? ['Comparer et accepter les offres des transporteurs', 'Suivre vos missions', 'Évaluer le transporteur après livraison']
    : ['Consulter les demandes compatibles avec vos camions', 'Proposer un prix', 'Suivre vos missions']

  async function resoumettre() {
    setErreur(null)
    setMessage(null)
    setActualisation(true)
    try {
      await api('/companies/me/resubmit', { method: 'POST' })
      await rafraichir()
      setMessage('Votre entreprise a été soumise à nouveau : elle est en attente de validation.')
    } catch (e) {
      setErreur(e.message)
    } finally {
      setActualisation(false)
    }
  }

  async function actualiser() {
    setErreur(null)
    setActualisation(true)
    try {
      await rafraichir()
    } catch (e) {
      setErreur(e.message)
    } finally {
      setActualisation(false)
    }
  }

  return (
    <section>
      <div className="titre-page">
        <h1>{titre}</h1>
        <button type="button" className="bouton bouton-secondaire" onClick={actualiser} disabled={actualisation}>
          {actualisation ? 'Actualisation…' : 'Actualiser le statut'}
        </button>
      </div>

      {location.state?.inscrit && <Alerte type="succes">Inscription enregistrée. Bienvenue sur FretOptim !</Alerte>}
      {erreur && <Alerte>{erreur}</Alerte>}

      {entreprise.statut === 'EN_ATTENTE' && (
        <Alerte type="attention" titre="Entreprise en attente de validation">
          Un administrateur doit valider votre entreprise. En attendant, vous ne pourrez pas {actionBloquee}.
        </Alerte>
      )}
      {entreprise.statut === 'REFUSE' && (
        <Alerte titre="Entreprise refusée par l'administrateur">
          <p>Motif : {entreprise.motifRefus}</p>
          <p>Corrigez ce qui est demandé (par exemple en déposant de nouvelles pièces ci-dessous), puis soumettez à nouveau votre entreprise.</p>
          <button type="button" className="bouton bouton-petit" onClick={resoumettre} disabled={actualisation}>
            Soumettre à nouveau
          </button>
        </Alerte>
      )}
      {message && <Alerte type="succes">{message}</Alerte>}
      {entreprise.statut === 'VALIDE' && (
        <Alerte type="succes" titre="Entreprise validée">Votre entreprise peut utiliser toutes les fonctions de la plateforme.</Alerte>
      )}

      <div className="cartes-2">
        <article className="carte">
          <h2>Mon entreprise</h2>
          <dl className="liste-def">
            <dt>Raison sociale</dt><dd>{entreprise.raisonSociale}</dd>
            <dt>Type</dt><dd>{entreprise.type === 'CHARGEUR' ? 'Chargeur' : 'Transporteur'}</dd>
            <dt>Ville</dt><dd>{entreprise.ville}</dd>
            <dt>Statut</dt><dd><BadgeStatut statut={entreprise.statut} /></dd>
          </dl>
        </article>
        <article className="carte">
          <h2>Mon compte</h2>
          <dl className="liste-def">
            <dt>Nom</dt><dd>{utilisateur.nomComplet}</dd>
            <dt>E-mail</dt><dd>{utilisateur.email}</dd>
          </dl>
        </article>
      </div>

      <div className="espace-haut"><PiecesJustificatives /></div>

      <article className="carte carte-attenuee">
        <h2>Bientôt disponible</h2>
        <p className="note">Ces fonctions seront ajoutées dans les prochains lots :</p>
        <ul>
          {prochainement.map((f) => <li key={f}>{f}</li>)}
        </ul>
      </article>
    </section>
  )
}
