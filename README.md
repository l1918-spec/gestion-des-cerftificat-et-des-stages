# ESTIN-Master, gestion des certifications et des stages

Module du Système Intégré de Gestion de l'ESTIN (SIG ESTIN), réalisé en méthode Scrum dans le cadre du module Master Scrum.

Les étudiants déclarent leurs certifications et leurs stages avec leurs justificatifs PDF. L'administration examine les dossiers, et le module calcule automatiquement l'admissibilité au Master : il faut au moins 4 dossiers validés, dans la limite de 3 par type.

## Équipe

| Membre | Rôle |
|---|---|
| Charif Lydia | Backend (Spring Boot) |
| Hamdaoui Touka | |
| Zaoudi Hadil | |
| Boufrouche Alyssa | |

## Structure du dépôt

| Dossier | Contenu |
|---|---|
| `backend/` | API REST Spring Boot 3, PostgreSQL, Flyway, JWT |
| `.github/workflows/` | Intégration continue (build, tests, démarrage sur PostgreSQL) |

## Démarrage rapide

Prérequis : Docker Desktop.

```bash
cd backend
docker compose up --build
```

| Service | Adresse |
|---|---|
| API | http://localhost:8080/api/v1 |
| Documentation Swagger | http://localhost:8080/swagger-ui.html |
| Boîte mail de test | http://localhost:8025 |

Comptes de démonstration (mot de passe `Estin2026dev`) :

| Rôle | Email |
|---|---|
| Étudiant | etudiant.demo@estin.dz |
| Examinateur | examinateur.demo@estin.dz |
| Administrateur | admin.demo@estin.dz |
| Administrateur habilité | superadmin.demo@estin.dz |

Vérification de bout en bout, dans un second terminal :

```bash
cd backend
./scripts/smoke-test.sh
```

Le détail de l'API, des règles métier, des statuts des dossiers et de la configuration se trouve dans [backend/README.md](backend/README.md).

## Fonctionnalités

- Connexion avec l'adresse institutionnelle @estin.dz, confirmée par un code envoyé par courriel et liée au dossier étudiant
- Déclaration des certifications (1 justificatif PDF) et des stages (attestation, convention et rapport en PDF)
- Brouillons, soumission, corrections et nouveau dépôt, avec conservation des versions précédentes
- Contrôle des quotas, blocage des doublons exacts et signalement des doublons suspects
- File d'examen, validation, refus ou demande de correction motivés, annulation motivée d'une validation
- Calcul automatique de l'admissibilité : Admissible, En attente de validation ou Seuil non atteint
- Espace étudiant, notifications, tableau de bord administratif, exports PDF et Excel
- Historique complet des dossiers et journal d'audit

## Organisation Git

- `main` reste stable et n'accepte que des Pull Requests relues.
- Chaque fonctionnalité est développée sur sa propre branche (`feature/...`).
- Une Pull Request doit passer l'intégration continue avant d'être fusionnée.

## Calendrier

| Étape | Dates | Contenu |
|---|---|---|
| Sprint 1 | 17 au 30 novembre | Cadrage, carte fonctionnelle, premières user stories |
| Sprint 2 | 1er au 14 décembre | User stories détaillées, maquettes prioritaires |
| Sprint 3 | 15 au 24 décembre | Développement du parcours principal |
| Revue finale | 28 au 30 décembre | Démonstration, validation, clôture du backlog |

Échéance ferme : 31 décembre 2026.
