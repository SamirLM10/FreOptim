import { useCallback, useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { Alerte, BadgeStatut, Chargement, dateHeure, LIBELLES_ROLE, Vide } from '../components/ui.jsx'

const ONGLETS = [
  ['EN_ATTENTE', 'En attente'],
  ['VALIDE', 'Validées'],
  ['REFUSE', 'Refusées'],
  ['', 'Toutes'],
]
const TAILLE = 20

export default function AdminEntreprises() {
  const [statut, setStatut] = useState('EN_ATTENTE')
  const [page, setPage] = useState(0)
  const [donnees, setDonnees] = useState(null)
  const [erreur, setErreur] = useState(null)
  const [selection, setSelection] = useState(null) // détail d'une entreprise
  const [message, setMessage] = useState(null)

  const charger = useCallback(async () => {
    setErreur(null)
    setDonnees(null)
    try {
      const filtre = statut ? `statut=${statut}&` : ''
      setDonnees(await api(`/admin/companies?${filtre}page=${page}&size=${TAILLE}`))
    } catch (e) {
      setErreur(e)
    }
  }, [statut, page])

  useEffect(() => {
    charger()
  }, [charger])

  async function ouvrir(id) {
    setMessage(null)
    try {
      setSelection(await api(`/admin/companies/${id}`))
    } catch (e) {
      setMessage({ type: 'erreur', texte: e.message })
    }
  }

  function apresDecision(entreprise, texte) {
    setSelection(null)
    setMessage({ type: 'succes', texte: `${entreprise.raisonSociale} : ${texte}` })
    charger()
  }

  const pages = donnees ? Math.max(1, Math.ceil(donnees.total / TAILLE)) : 1

  return (
    <section>
      <div className="titre-page">
        <h1>Validation des entreprises</h1>
      </div>

      <div className="onglets" role="tablist">
        {ONGLETS.map(([valeur, libelle]) => (
          <button key={libelle} type="button" role="tab" aria-selected={statut === valeur}
                  className={statut === valeur ? 'onglet onglet-actif' : 'onglet'}
                  onClick={() => { setStatut(valeur); setPage(0); setMessage(null) }}>
            {libelle}
          </button>
        ))}
      </div>

      {message && <Alerte type={message.type}>{message.texte}</Alerte>}
      {erreur && (
        <Alerte titre={erreur.status === 403 ? 'Accès interdit' : 'Chargement impossible'}>{erreur.message}</Alerte>
      )}
      {!donnees && !erreur && <Chargement />}
      {donnees && donnees.items.length === 0 && <Vide>Aucune entreprise dans cette catégorie.</Vide>}

      {donnees && donnees.items.length > 0 && (
        <>
          <div className="tableau-conteneur">
            <table className="tableau">
              <thead>
                <tr>
                  <th>Entreprise</th>
                  <th>Type</th>
                  <th>Ville</th>
                  <th>N° RC</th>
                  <th>Inscrite le</th>
                  <th>Statut</th>
                  <th><span className="sr-only">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {donnees.items.map((e) => (
                  <tr key={e.id}>
                    <td>{e.raisonSociale}</td>
                    <td>{LIBELLES_ROLE[e.type]}</td>
                    <td>{e.ville}</td>
                    <td>{e.numeroRC}</td>
                    <td>{dateHeure(e.dateCreation)}</td>
                    <td><BadgeStatut statut={e.statut} /></td>
                    <td><button type="button" className="bouton bouton-petit" onClick={() => ouvrir(e.id)}>
                      {e.statut === 'EN_ATTENTE' ? 'Examiner' : 'Voir'}
                    </button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="pagination">
            <button type="button" className="bouton bouton-secondaire bouton-petit" disabled={page === 0}
                    onClick={() => setPage(page - 1)}>Précédent</button>
            <span>Page {page + 1} / {pages} — {donnees.total} entreprise(s)</span>
            <button type="button" className="bouton bouton-secondaire bouton-petit" disabled={page + 1 >= pages}
                    onClick={() => setPage(page + 1)}>Suivant</button>
          </div>
        </>
      )}

      {selection && (
        <DetailEntreprise entreprise={selection} onFermer={() => setSelection(null)} onDecision={apresDecision} />
      )}
    </section>
  )
}

function DetailEntreprise({ entreprise: e, onFermer, onDecision }) {
  const [mode, setMode] = useState(null) // null | 'valider' | 'refuser'
  const [motif, setMotif] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState(null)
  const enAttente = e.statut === 'EN_ATTENTE'

  async function confirmer() {
    if (mode === 'refuser' && !motif.trim()) {
      setErreur('Le motif du refus est obligatoire.')
      return
    }
    setErreur(null)
    setEnvoi(true)
    try {
      if (mode === 'valider') {
        const r = await api(`/admin/companies/${e.id}/validate`, { method: 'POST' })
        onDecision(r, 'entreprise validée.')
      } else {
        const r = await api(`/admin/companies/${e.id}/reject`, { method: 'POST', body: { motif } })
        onDecision(r, 'entreprise refusée.')
      }
    } catch (err) {
      setErreur(err.message)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <div className="modale-fond" role="presentation" onClick={onFermer}>
      <div className="modale" role="dialog" aria-modal="true" aria-labelledby="titre-detail"
           onClick={(ev) => ev.stopPropagation()}>
        <div className="titre-page">
          <h2 id="titre-detail">{e.raisonSociale}</h2>
          <BadgeStatut statut={e.statut} />
        </div>

        <dl className="liste-def">
          <dt>Type</dt><dd>{LIBELLES_ROLE[e.type]}</dd>
          <dt>N° RC</dt><dd>{e.numeroRC}</dd>
          <dt>Téléphone</dt><dd>{e.telephone}</dd>
          <dt>E-mail</dt><dd>{e.email || '—'}</dd>
          <dt>Adresse</dt><dd>{e.adresse || '—'}, {e.ville}</dd>
          <dt>Inscrite le</dt><dd>{dateHeure(e.dateCreation)}</dd>
          {e.dateDecision && (<><dt>Décision</dt><dd>{dateHeure(e.dateDecision)}{e.validateur ? ` par ${e.validateur}` : ''}</dd></>)}
          {e.motifRefus && (<><dt>Motif du refus</dt><dd>{e.motifRefus}</dd></>)}
        </dl>

        <h3>Utilisateurs</h3>
        <ul className="liste-simple">
          {e.utilisateurs.map((u) => (
            <li key={u.id}>{u.nomComplet} — {u.email}{!u.actif && ' (désactivé)'}</li>
          ))}
        </ul>
        <p className="note">Les pièces justificatives seront consultables ici à partir du lot des documents.</p>

        {erreur && <Alerte>{erreur}</Alerte>}

        {mode === 'refuser' && (
          <label className="champ">
            <span className="champ-label">Motif du refus (obligatoire)</span>
            <textarea rows={3} maxLength={1000} value={motif} onChange={(ev) => setMotif(ev.target.value)} autoFocus />
          </label>
        )}
        {mode === 'valider' && <Alerte type="attention">Confirmer la validation de cette entreprise ?</Alerte>}

        <div className="actions actions-droite">
          {mode ? (
            <>
              <button type="button" className="bouton bouton-secondaire" onClick={() => { setMode(null); setErreur(null) }}
                      disabled={envoi}>Annuler</button>
              <button type="button" className={mode === 'refuser' ? 'bouton bouton-danger' : 'bouton'}
                      onClick={confirmer} disabled={envoi}>
                {envoi ? 'Envoi…' : mode === 'refuser' ? 'Confirmer le refus' : 'Confirmer la validation'}
              </button>
            </>
          ) : (
            <>
              <button type="button" className="bouton bouton-secondaire" onClick={onFermer}>Fermer</button>
              {enAttente && (
                <>
                  <button type="button" className="bouton bouton-danger" onClick={() => setMode('refuser')}>Refuser</button>
                  <button type="button" className="bouton" onClick={() => setMode('valider')}>Valider</button>
                </>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}
