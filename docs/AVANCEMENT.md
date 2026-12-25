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
| B | Matching par règles expliqué (C1–C6), demandes compatibles | ✅ testé (backend ; écran avec le lot C) | voir git log |
| C | Offres, acceptation transactionnelle, mission (RM2–RM4, 409) | à faire | |
| D | Missions, historique, incidents, évaluation (RM6) | à faire | |
| E | Carte OSM + position simulée, e-mails (mode local) | à faire | |
| F | Administration : statistiques, supervision, utilisateurs | à faire | |
| G | Interface : pages de la section 9.1, cohérence, responsive | à faire | |
| H | Sécurité : revue et corrections | à faire | |
| Test général | Base vide, tests backend, build, navigateur, scénario complet | à faire | |
| Livraison | README, rapport de tests, script vidéo, archive, 18.6 | à faire | |

## Derniers résultats de tests
- Lot A : 44 tests unitaires + 62 tests d'intégration réussis (base `fretoptim_test`).
- Lot B : MoteurMatchingTest 15/15, MatchingIT 5/5.
