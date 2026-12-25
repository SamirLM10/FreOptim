# FretOptim

Plateforme web B2B de mise en relation entre **chargeurs** (marchandises à transporter) et **transporteurs** (camions).
Mini-projet Jakarta EE – ENSIASD, 2026–2027.

- Backend : **Jakarta EE 10** (JAX-RS, CDI, EJB, JPA, JTA, Bean Validation) sur **WildFly 41**. Aucun Spring.
- Frontend : **React** (Vite).
- Base : **PostgreSQL 19**.
- Installation et lancement **en local, sans Docker**.

> État actuel : **lot 5** — inscription, connexion/déconnexion, rôles, validation des entreprises par l'administrateur, journal d'audit, pièces justificatives paramétrables, référentiels, flotte des transporteurs, demandes de transport (publication avec RM1, modification, annulation, expiration automatique). Les lots suivants sont décrits dans `docs/CONCEPTION.md`, section 11.

## Documentation
| Fichier | Contenu |
|---|---|
| `docs/FretOptim_Cahier_des_charges_et_Prompts_Claude_Code.docx` | Cahier des charges (source de vérité) |
| `docs/DECISIONS.md` | Décisions validées et points à confirmer |
| `docs/CONCEPTION.md` | Conception détaillée (diagrammes, modèle de données, API, lots) |

## Structure
```
backend/    projet Maven -> fretoptim.war (déployé sur WildFly)
frontend/   projet React (Vite)
database/   create-database.ps1, migrate.ps1, migrations/V###__*.sql
scripts/    configuration WildFly, démarrage, déploiement, arrêt
```

## Prérequis (versions vérifiées)
| Outil | Version |
|---|---|
| Java (JDK) | 22.0.2 (le code est compilé pour Java 21 ; un JDK 21 LTS convient aussi) |
| Maven | 3.9.x |
| WildFly | 41.0.0.Final |
| PostgreSQL | 19.0 (service démarré) |
| Node.js / npm | 22.14.0 / 10.9.2 |

## Installation (une seule fois)

Toutes les commandes se lancent dans PowerShell, **depuis la racine du projet**.

1. **Configuration locale**
   ```powershell
   Copy-Item .env.example .env
   ```
   Puis éditer `.env` : chemin de WildFly (`FRETOPTIM_WILDFLY_HOME`), mot de passe de la base (`FRETOPTIM_DB_PASSWORD`), secret JWT. Le fichier `.env` n'est **jamais** versionné.

2. **Base de données** (demande le mot de passe du super-utilisateur `postgres`, qui n'est pas enregistré)
   ```powershell
   powershell -ExecutionPolicy Bypass -File database\create-database.ps1
   powershell -ExecutionPolicy Bypass -File database\migrate.ps1
   powershell -ExecutionPolicy Bypass -File database\migrate.ps1 -Test
   ```

3. **WildFly** (serveur arrêté) : installe le pilote PostgreSQL et crée la datasource `java:jboss/datasources/FretOptimDS`. Les identifiants sont lus dans les variables d'environnement : aucun secret n'est écrit dans `standalone.xml`.
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\setup-wildfly.ps1
   ```

4. **Frontend**
   ```powershell
   cd frontend; npm install; cd ..
   ```

## Lancement
```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-wildfly.ps1     # démarre WildFly avec les variables de .env
powershell -ExecutionPolicy Bypass -File scripts\deploy-backend.ps1    # compile et déploie fretoptim.war
cd frontend; npm run dev                                               # http://localhost:5173
```
- API : http://localhost:8080/fretoptim/api/health
- Interface : http://localhost:5173 (Vite redirige `/api` vers WildFly)

> ⚠️ WildFly doit être lancé avec `scripts\start-wildfly.ps1` : c'est ce script qui transmet les variables de `.env` à la datasource.
> Ne pas lancer en même temps un autre WildFly (ports 8080 et 9990).

## Tests
```powershell
cd backend; mvn package; cd ..                                                 # tests unitaires seuls
powershell -ExecutionPolicy Bypass -File scripts\run-integration-tests.ps1     # unitaires + intégration
```
`run-integration-tests.ps1` redémarre WildFly sur la base **`fretoptim_test`**, déploie, lance `mvn verify -Pintegration`, puis arrête WildFly. Relancer ensuite `start-wildfly.ps1` pour revenir sur la base principale.

## API disponible (lot 1)
| Méthode | Route | Accès |
|---|---|---|
| GET | `/api/health` | public |
| GET | `/api/cities`, `/api/truck-types`, `/api/cargo-categories` | public (éléments actifs) |
| GET / POST | `/api/admin/cities`, `/api/admin/truck-types`, `/api/admin/cargo-categories` | ADMIN |
| PUT | `/api/admin/cities/{id}`, `/api/admin/truck-types/{id}`, `/api/admin/cargo-categories/{id}` (désactiver : `"actif": false`) | ADMIN |
| POST | `/api/auth/register` | public (CHARGEUR ou TRANSPORTEUR, jamais ADMIN) |
| POST | `/api/auth/login` | public |
| POST | `/api/auth/logout` | connecté (le jeton est révoqué côté serveur) |
| GET | `/api/auth/me` | connecté |
| GET | `/api/admin/companies?statut=EN_ATTENTE` | ADMIN |
| GET | `/api/admin/companies/{id}` | ADMIN |
| POST | `/api/admin/companies/{id}/validate` | ADMIN |
| POST | `/api/admin/companies/{id}/reject` (corps `{"motif": "..."}`, obligatoire) | ADMIN |
| GET | `/api/admin/audit` | ADMIN |
| POST | `/api/companies/me/resubmit` (entreprise refusée → en attente) | CHARGEUR, TRANSPORTEUR |
| GET | `/api/document-types?cible=ENTREPRISE` | connecté |
| POST | `/api/documents` (multipart : `typeDocumentId`, `fichier` ; PDF/JPEG/PNG, 5 Mo max) | CHARGEUR, TRANSPORTEUR |
| GET | `/api/documents` | CHARGEUR, TRANSPORTEUR (documents de son entreprise) |
| GET | `/api/documents/{id}/file` | entreprise propriétaire, ADMIN |
| GET / POST | `/api/admin/document-types` | ADMIN |
| PUT | `/api/admin/document-types/{id}` | ADMIN |
| POST | `/api/admin/documents/{id}/validate` · `/reject` (corps `{"motif": "..."}`) | ADMIN |

| GET / POST | `/api/trucks` · GET / PUT `/api/trucks/{id}` | TRANSPORTEUR (ses camions) |
| GET / POST | `/api/drivers` · GET / PUT `/api/drivers/{id}` | TRANSPORTEUR (ses chauffeurs) |
| GET / POST | `/api/availabilities` · PUT / DELETE `/api/availabilities/{id}` | TRANSPORTEUR (ses disponibilités) |
| POST | `/api/admin/drivers/{id}/validate` · `/reject` (corps `{"motif": "..."}`) | ADMIN |

| POST / GET | `/api/transport-requests` (`?statut=`) · GET / PUT `/api/transport-requests/{id}` | CHARGEUR (POST : entreprise validée, RM1) |
| POST | `/api/transport-requests/{id}/cancel` | CHARGEUR propriétaire |
| GET | `/api/admin/transport-requests` · POST `/api/admin/transport-requests/expire` | ADMIN |

Pour une pièce de camion ou de chauffeur, `POST /api/documents` reçoit aussi `camionId` ou `chauffeurId`.

Les fichiers déposés sont stockés dans `FRETOPTIM_UPLOAD_DIR` (hors du dépôt Git), sous un nom aléatoire.

Authentification : en-tête `Authorization: Bearer <jeton>` (jeton renvoyé par `/api/auth/login`, valable 8 h).

## Arrêt
```powershell
powershell -ExecutionPolicy Bypass -File scripts\stop-wildfly.ps1
```
Le serveur Vite s'arrête avec `Ctrl+C`.

## Contrôle de santé
`GET /api/health` renvoie **200** si l'application et PostgreSQL répondent, **503** si la base est inaccessible :
```json
{
  "status": "UP",
  "application": "FretOptim",
  "timestamp": "2026-12-25T01:00:00Z",
  "database": { "status": "UP", "name": "fretoptim", "version": "19.0", "schemaVersion": 1, "responseTimeMs": 4 }
}
```

## Dépannage
| Problème | Solution |
|---|---|
| `PKIX path building failed` avec Maven | Un antivirus ou un VPN intercepte le HTTPS. `backend/.mvn/jvm.config` fait utiliser à Maven les certificats de Windows (`Windows-ROOT`) ; lancer Maven depuis `backend/` ou avec `-f backend/pom.xml`. |
| Connexion toujours refusée (401) alors que le jeton est fourni | Vérifier `integrated-jaspi=false` sur le domaine `other` d'Undertow (appliqué par `setup-wildfly.ps1`). |
| `/api/health` renvoie 503 | PostgreSQL arrêté, ou WildFly lancé sans `start-wildfly.ps1` (variables absentes). |
| Ports 8080/9990 occupés | Arrêter l'autre WildFly. |
| `fe_sendauth: no password supplied` | Mot de passe absent ou faux dans `.env`. |

## Comptes de démonstration (consignes ENSIASD, section 18.2)
Créés automatiquement au démarrage de l'application si `FRETOPTIM_DEMO_ACCOUNTS=true` (sans doublon au redémarrage), et **désactivés** si la variable vaut `false`. Mot de passe commun `ENSIASD2026`, stocké haché. Les comptes CHARGEUR et TRANSPORTEUR sont rattachés à des entreprises de démonstration déjà validées. Le login est insensible aux majuscules.

| Rôle | Login |
|---|---|
| ADMIN | ENSIASD@admin.com |
| CHARGEUR | ENSIASD@CHARGEUR.com |
| TRANSPORTEUR | ENSIASD@TRANSPORTEUR.com |

Ces comptes ne doivent **jamais** être actifs dans un déploiement réel.
