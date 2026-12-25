import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '../api/client.js'
import { TableauDocuments } from './documents.jsx'
import { Alerte, BadgeStatut, Chargement, Vide } from './ui.jsx'

const TAILLE_MAX_MO = 5
const EXTENSIONS = '.pdf,.jpg,.jpeg,.png'

/** Pièces justificatives de l'entreprise connectée : liste attendue, dépôt, suivi. */
export default function PiecesJustificatives() {
  const [types, setTypes] = useState(null)
  const [documents, setDocuments] = useState(null)
  const [erreur, setErreur] = useState(null)
  const [message, setMessage] = useState(null)

  const charger = useCallback(async () => {
    setErreur(null)
    try {
      const [t, d] = await Promise.all([api('/document-types?cible=ENTREPRISE'), api('/documents')])
      setTypes(t)
      setDocuments(d)
    } catch (e) {
      setErreur(e.message)
    }
  }, [])

  useEffect(() => {
    charger()
  }, [charger])

  /** Dernier document déposé pour chaque type (la liste arrive triée du plus récent au plus ancien). */
  const dernierParType = {}
  for (const d of documents ?? []) if (!dernierParType[d.typeDocumentId]) dernierParType[d.typeDocumentId] = d

  return (
    <article className="carte">
      <h2>Mes pièces justificatives</h2>
      <p className="note">PDF, JPEG ou PNG, {TAILLE_MAX_MO} Mo maximum. Chaque pièce est vérifiée par un administrateur.</p>
      {erreur && <Alerte titre="Chargement impossible">{erreur}</Alerte>}
      {message && <Alerte type={message.type}>{message.texte}</Alerte>}
      {!erreur && (types === null || documents === null) && <Chargement />}

      {types && types.length === 0 && (
        <Vide>Aucune pièce n'est demandée pour le moment : la liste sera publiée par l'administrateur.</Vide>
      )}

      {types && types.length > 0 && (
        <ul className="liste-pieces">
          {types.map((t) => (
            <LignePiece key={t.id} type={t} dernier={dernierParType[t.id]}
                        onDepose={(nom) => { setMessage({ type: 'succes', texte: `${nom} déposé : en attente de vérification.` }); charger() }}
                        onErreur={(texte) => setMessage({ type: 'erreur', texte })} />
          ))}
        </ul>
      )}

      {documents && documents.length > 0 && (
        <>
          <h3>Historique des dépôts</h3>
          <TableauDocuments documents={documents} onErreur={(texte) => setMessage({ type: 'erreur', texte })} />
        </>
      )}
    </article>
  )
}

function LignePiece({ type, dernier, onDepose, onErreur }) {
  const champ = useRef(null)
  const [envoi, setEnvoi] = useState(false)

  async function choisir(e) {
    const fichier = e.target.files?.[0]
    e.target.value = ''
    if (!fichier) return
    if (fichier.size > TAILLE_MAX_MO * 1024 * 1024) {
      onErreur(`« ${fichier.name} » dépasse ${TAILLE_MAX_MO} Mo.`)
      return
    }
    const formulaire = new FormData()
    formulaire.append('typeDocumentId', type.id)
    formulaire.append('fichier', fichier)
    setEnvoi(true)
    try {
      await api('/documents', { method: 'POST', body: formulaire })
      onDepose(fichier.name)
    } catch (err) {
      onErreur(err.message)
    } finally {
      setEnvoi(false)
    }
  }

  const peutDeposer = !dernier || dernier.statut === 'REFUSE'
  return (
    <li className="piece">
      <div>
        <strong>{type.libelle}</strong>
        {type.obligatoire && <span className="badge badge-obligatoire">Obligatoire</span>}
        <div className="note">
          {dernier ? <>Dernier dépôt : <BadgeStatut statut={dernier.statut} />{dernier.motif && ` — ${dernier.motif}`}</> : 'Non déposée'}
        </div>
      </div>
      <input ref={champ} type="file" accept={EXTENSIONS} onChange={choisir} hidden />
      <button type="button" className={peutDeposer ? 'bouton bouton-petit' : 'bouton bouton-secondaire bouton-petit'}
              onClick={() => champ.current.click()} disabled={envoi}>
        {envoi ? 'Envoi…' : dernier ? 'Déposer une nouvelle version' : 'Déposer'}
      </button>
    </li>
  )
}
