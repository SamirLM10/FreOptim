// Client HTTP unique vers l'API FretOptim (/api, redirigé vers WildFly par Vite).
// Toutes les erreurs sont converties en ApiError { status, code, message, details }.

export class ApiError extends Error {
  constructor(status, code, message, details = []) {
    super(message)
    this.status = status
    this.code = code
    this.details = details
  }

  /** Message d'erreur du champ donné (renvoyé par le serveur en 400 VALIDATION), ou undefined. */
  champ(nom) {
    return this.details.find((d) => d.champ === nom)?.message
  }
}

let jetonCourant = null
let surSessionExpiree = () => {}

export function definirJeton(jeton) {
  jetonCourant = jeton
}

/** Appelé quand le serveur répond 401 alors qu'un jeton était envoyé (jeton expiré ou révoqué). */
export function definirSurSessionExpiree(callback) {
  surSessionExpiree = callback
}

export async function api(chemin, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (jetonCourant) headers.Authorization = `Bearer ${jetonCourant}`

  let reponse
  try {
    reponse = await fetch(`/api${chemin}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'RESEAU', 'Serveur injoignable. Vérifiez votre connexion ou réessayez plus tard.')
  }

  if (reponse.status === 204) return null
  const estJson = (reponse.headers.get('content-type') || '').includes('application/json')
  const donnees = estJson ? await reponse.json().catch(() => null) : null

  if (reponse.ok) return donnees

  if (reponse.status === 401 && jetonCourant) surSessionExpiree()
  if (donnees?.code) throw new ApiError(reponse.status, donnees.code, donnees.message, donnees.details || [])
  if (reponse.status === 502 || reponse.status === 504) {
    throw new ApiError(reponse.status, 'BACKEND_INJOIGNABLE', 'Le serveur FretOptim ne répond pas (WildFly est-il démarré ?).')
  }
  throw new ApiError(reponse.status, 'ERREUR', `Erreur inattendue du serveur (HTTP ${reponse.status}).`)
}
