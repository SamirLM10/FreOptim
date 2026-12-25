# FretOptim – Avancement

Mis à jour à la fin de chaque lot. « Testé » = couvert par des tests automatiques exécutés et réussis.

| Lot | Contenu | État | Commit |
|---|---|---|---|
| 0 | Squelette (Maven/WildFly, React, PostgreSQL, /api/health) | ✅ testé | a69e3d4 |
| 1 | Connexion, rôles, inscription, validation des entreprises, audit, comptes ENSIASD | ✅ testé | 2663481 |
| 2 | Pièces justificatives paramétrables, dépôt sécurisé, validation | ✅ testé | b53cee5 |
| 3 | Référentiels (villes, types de camion, catégories) | ✅ testé | 0477bb4 |
| 4 | Flotte (camions, chauffeurs, disponibilités) | ✅ testé | cca925d |
| A (5) | Demandes de fret : publication (RM1), modification, annulation, expiration (RM5/D6) | ✅ testé | voir git log |
| B | Matching par règles expliqué (C1–C6), demandes compatibles | ✅ testé | voir git log |
| C | Offres, comparaison, acceptation transactionnelle, mission (RM1–RM4, 409, concurrence) | ✅ testé | voir git log |
| D | Missions, historique, chauffeur, annulation, incidents, évaluation (RM6) | ✅ testé | voir git log |
| E | Carte OSM + position simulée, e-mails (mode local) | ✅ testé (mode log + SMTP en panne : l'opération réussit, échec tracé) | voir git log |
| F | Administration : tableau de bord statistique, supervision (missions, offres, incidents, évaluations, notifications), utilisateurs, recherche d'entreprise | ✅ testé | voir git log |
| G | Interface : tableaux de bord par rôle, toutes les pages 9.1 vérifiées dans Edge, mobile sans débordement | ✅ testé (Playwright) | voir git log |
| H | Sécurité : revue, en-têtes HTTP, limite de connexion, validation des entrées (aucune erreur 500), XSS/injection | ✅ testé | voir git log |
| Test général | Base vide, tests backend, build, navigateur, scénario complet | à faire | |
| Livraison | README, rapport de tests, script vidéo, archive, 18.6 | à faire | |

## Derniers résultats de tests
- Lot A : 44 tests unitaires + 62 tests d'intégration réussis (base `fretoptim_test`).
- Lot B : MoteurMatchingTest 15/15, MatchingIT 5/5.
- Lots C–E : 71 tests unitaires + 81 tests d'intégration réussis ; scénario Playwright complet (Edge) réussi sans erreur console.
- Lots F–G : AdminPilotageIT 3/3, AdminEntrepriseIT 6/6 ; Playwright 10/10 (pages des 3 rôles, accès, inscription, scénario complet, mobile). Défauts corrigés : débordement du menu sur mobile, matching trop lent sur gros volume (chargement groupé), absence de recherche d'entreprise.
- Lot H : 73 tests unitaires + 89 tests d'intégration réussis ; NotificationEchecIT (SMTP injoignable) réussi. Défauts corrigés : 500 sur statut invalide (supervision), 500 sur corps JSON du mauvais type, 405 au lieu de 404 sur identifiant non numérique.
