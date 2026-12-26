# Données de démonstration

Avec le profil `dev`, l'application prépare au démarrage un jeu de données réaliste pour la démonstration. Les PDF sont de vrais fichiers lisibles, générés à la volée. Rien n'est recréé si l'étudiant a déjà des dossiers, donc le redémarrage ne duplique rien.

Mot de passe de tous les comptes : `Estin2026dev`

| Compte | Situation | Admissibilité |
|---|---|---|
| etudiant.demo@estin.dz | 2 certifications et 1 stage validés, 1 certification soumise, 1 stage en cours de vérification | En attente de validation |
| sara.demo@estin.dz | 2 certifications et 2 stages validés | Admissible |
| yacine.demo@estin.dz | 1 certification validée, 1 stage à compléter, 1 certification refusée | Seuil non atteint |
| nour.demo@estin.dz | 1 brouillon de certification | Seuil non atteint |
| riad.demo@estin.dz | Aucun dossier, réservé au script `scripts/smoke-test.sh` | Seuil non atteint |
| examinateur.demo@estin.dz | Examinateur | |
| admin.demo@estin.dz | Administrateur | |
| superadmin.demo@estin.dz | Administrateur habilité | |

## Scénario du brouillon du sprint 1

1. Se connecter avec `etudiant.demo@estin.dz` : 3 dossiers validés, statut « En attente de validation ».
2. Se connecter avec `examinateur.demo@estin.dz` et ouvrir la file d'examen (`GET /api/v1/admin/records?status=IN_REVIEW`).
3. Valider le stage « Développement d'une API de supervision » (`POST /api/v1/admin/records/{id}/decision` avec `{"decision":"APPROVED"}`).
4. L'étudiant passe à « Admissible », reçoit une notification, et la liste administrative est mise à jour.

## Désactivation

```bash
APP_DEMO_ENABLED=false
```

Pour repartir de zéro avec Docker : `docker compose down -v && docker compose up --build`.
