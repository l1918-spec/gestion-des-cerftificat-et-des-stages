# ESTIN-Master, backend

API REST du module de gestion des certifications et des stages du SIG ESTIN : déclaration des dossiers par les étudiants, examen par l'administration, calcul automatique de l'admissibilité au Master, tableau de bord, exports et traçabilité.

Conforme à la charte d'API v0.1 (préfixe `/api/v1`, réponses `{ success, data, message }`, pagination `page` à partir de 1).

## Stack

| Élément | Choix |
|---|---|
| Langage | Java 21 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Security, OAuth2 Resource Server, Validation, Mail, Actuator) |
| Base de données | PostgreSQL 16, migrations Flyway |
| Authentification | JWT HS256 signé par le serveur, comptes liés à la base étudiante |
| Documents | Stockage fichier privé, PDF uniquement, contrôle du contenu réel |
| Exports | Excel (Apache POI) et PDF (OpenPDF) |
| Documentation API | OpenAPI, Swagger UI sur `/swagger-ui.html` |

## Démarrage rapide

### Avec Docker (recommandé)

```bash
cd backend
docker compose up --build
```

| Service | Adresse |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Boîte mail de test (Mailpit) | http://localhost:8025 |

### Sans Docker

Prérequis : JDK 21, Maven 3.9, PostgreSQL 16 avec une base `estin_master`.

```bash
cd backend
cp .env.example .env
set -a && source .env && set +a
mvn spring-boot:run
```

Le profil `dev` charge des étudiants et des comptes de démonstration. Avec `MAIL_ENABLED=false`, les codes de confirmation sont affichés dans les logs au lieu d'être envoyés.

### Comptes de démonstration (profil `dev` uniquement)

Mot de passe commun : `Estin2026dev`

| Rôle | Email |
|---|---|
| Étudiant | etudiant.demo@estin.dz |
| Examinateur | examinateur.demo@estin.dz |
| Administrateur | admin.demo@estin.dz |
| Administrateur habilité | superadmin.demo@estin.dz |

D'autres étudiants (`sara.demo@estin.dz`, `yacine.demo@estin.dz`, ...) existent dans la base étudiante sans compte, pour tester l'inscription avec code de confirmation.

## Configuration

| Variable | Rôle | Défaut |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Connexion PostgreSQL | base locale `estin_master` |
| `JWT_SECRET` | Clé de signature, 32 caractères minimum | obligatoire hors profil `dev` |
| `JWT_EXPIRATION_MINUTES` | Durée de validité du jeton | 120 |
| `ALLOWED_EMAIL_DOMAIN` | Domaine institutionnel accepté | estin.dz |
| `STORAGE_ROOT` | Dossier privé des PDF | ./storage |
| `MAX_FILE_SIZE_BYTES` | Taille maximale d'un PDF | 10 Mo |
| `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM` | Envoi des courriels | désactivé |
| `CORS_ALLOWED_ORIGINS` | Origines du frontend | localhost:3000 et 5173 |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | Crée un administrateur habilité au premier démarrage | vide |

## Rôles

| Rôle | Droits |
|---|---|
| `STUDENT` | Gère ses propres dossiers, brouillons, pièces et corrections, consulte son admissibilité et ses notifications |
| `REVIEWER` | File d'examen, consultation des dossiers et des PDF, décisions (validation, refus, demande de correction), historique, tableau de bord |
| `ADMIN` | Droits de l'examinateur, plus rapports et exports PDF/Excel |
| `SUPER_ADMIN` | Tous les droits, plus annulation motivée d'une validation, modification d'une décision, seuil d'admissibilité, import des étudiants, comptes du personnel, journal d'audit |

Les droits sont vérifiés côté serveur à chaque requête. Un étudiant ne voit que ses dossiers (réponse 404 sinon). Le personnel ne voit jamais les brouillons.

## Règles métier

- Inscription uniquement avec une adresse `@estin.dz` présente dans la base étudiante, un seul compte par étudiant, confirmation par code à 6 chiffres envoyé par courriel (15 minutes, 5 essais).
- Verrouillage du compte 15 minutes après 5 échecs de connexion, limitation de débit sur les endpoints d'authentification.
- Maximum 3 certifications et 3 stages par étudiant. Les brouillons ne comptent pas. Les dossiers soumis, en examen, à compléter ou validés occupent une place. Un refus libère la place.
- Une certification exige son justificatif PDF. Un stage exige l'attestation, la convention et le rapport en PDF. La soumission est refusée tant qu'une pièce ou un champ obligatoire manque.
- Doublon exact (même intitulé, organisme et date pour une certification, même organisme et mêmes dates pour un stage) : bloqué parmi les dossiers actifs de l'étudiant. Doublon suspect (même intitulé avec une autre date, stages qui se chevauchent chez le même organisme, PDF identique déjà déposé, y compris par un autre étudiant) : signalé à l'examinateur.
- Seuls les dossiers validés comptent. Admissible à partir de 4 dossiers validés. En attente de validation si les dossiers encore ouverts peuvent permettre d'atteindre le seuil. Sinon, seuil non atteint.
- Recalcul immédiat de l'admissibilité après chaque soumission, retrait, décision ou modification de décision. Le seuil est paramétrable par l'administrateur habilité, ce qui recalcule tous les étudiants. Une réconciliation complète tourne au démarrage et chaque nuit à 2 h 30.
- Chaque création, modification, dépôt de pièce, soumission et décision est historisé. Chaque soumission conserve un instantané complet du dossier. Les anciennes versions des PDF restent consultables.

## Cycle de vie d'un dossier

```mermaid
stateDiagram-v2
    [*] --> DRAFT: création
    DRAFT --> SUBMITTED: soumission (pièces, quota, doublons vérifiés)
    SUBMITTED --> DRAFT: retrait par l'étudiant
    SUBMITTED --> IN_REVIEW: prise en charge
    SUBMITTED --> APPROVED: décision
    SUBMITTED --> REJECTED: décision motivée
    SUBMITTED --> NEEDS_COMPLETION: décision motivée
    IN_REVIEW --> APPROVED: décision
    IN_REVIEW --> REJECTED: décision motivée
    IN_REVIEW --> NEEDS_COMPLETION: décision motivée
    NEEDS_COMPLETION --> SUBMITTED: correction et nouveau dépôt
    APPROVED --> NEEDS_COMPLETION: annulation motivée (SUPER_ADMIN)
    APPROVED --> REJECTED: annulation motivée (SUPER_ADMIN)
    REJECTED --> APPROVED: modification de décision (SUPER_ADMIN)
    REJECTED --> NEEDS_COMPLETION: modification de décision (SUPER_ADMIN)
    NEEDS_COMPLETION --> APPROVED: modification de décision (SUPER_ADMIN)
    NEEDS_COMPLETION --> REJECTED: modification de décision (SUPER_ADMIN)
    DRAFT --> [*]: suppression du brouillon
```

| Statut | Libellé | Modifiable par l'étudiant | Occupe une place | Compte pour l'admissibilité |
|---|---|---|---|---|
| `DRAFT` | Brouillon | Oui | Non | Non |
| `SUBMITTED` | Soumis pour validation | Non (retrait possible) | Oui | En attente |
| `IN_REVIEW` | En cours de vérification | Non | Oui | En attente |
| `NEEDS_COMPLETION` | À compléter | Oui | Oui | En attente |
| `APPROVED` | Validé | Non | Oui | Oui |
| `REJECTED` | Refusé | Non | Non | Non |

## Endpoints

Tous les chemins commencent par `/api/v1`. Le détail des schémas est dans Swagger.

### Authentification

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/auth/register` | public |
| POST | `/auth/verify` | public, renvoie le jeton |
| POST | `/auth/resend-code` | public |
| POST | `/auth/login` | public |
| POST | `/auth/forgot-password`, `/auth/reset-password` | public |
| POST | `/auth/change-password` | connecté |
| GET | `/auth/me` | connecté |

### Espace étudiant

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/me/dashboard` | Profil, admissibilité, quotas, compteurs par statut, remarques, notifications non lues |
| GET | `/me/eligibility` | Détail du calcul |
| GET | `/me/quotas` | Places utilisées et restantes par type |
| GET | `/me/records?type=&status=` | Liste paginée des dossiers |
| GET | `/me/notifications?unreadOnly=` | Notifications |
| POST | `/me/notifications/{id}/read`, `/me/notifications/read-all` | Marquer comme lues |
| POST, GET | `/certifications` | Créer un brouillon, lister |
| GET, PATCH | `/certifications/{id}` | Détail, modification (brouillon ou à compléter) |
| POST | `/certifications/{id}/submit` | Soumettre |
| POST | `/certifications/{id}/documents` | Déposer ou remplacer le PDF (multipart, champ `file`) |
| POST, GET | `/internships` | Créer un brouillon, lister |
| GET, PATCH | `/internships/{id}` | Détail, modification |
| POST | `/internships/{id}/submit` | Soumettre |
| POST | `/internships/{id}/documents?kind=` | `INTERNSHIP_ATTESTATION`, `INTERNSHIP_AGREEMENT` ou `INTERNSHIP_REPORT` |
| GET | `/records/{id}`, `/records/{id}/history` | Détail et historique (propriétaire ou personnel) |
| DELETE | `/records/{id}` | Supprimer un brouillon |
| POST | `/records/{id}/withdraw` | Retirer un dossier soumis pas encore pris en charge |
| POST | `/records/check-duplicate` | Contrôle préalable de doublon et de quota |
| GET | `/documents/{id}/content?download=` | PDF, propriétaire ou personnel uniquement |

### Administration

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/admin/records?status=&type=&studentId=&q=&program=&specialty=&year=&suspectedDuplicate=&submittedFrom=&submittedTo=&decidedFrom=&decidedTo=` | personnel |
| GET | `/admin/records/{id}` | personnel : dossier, étudiant, admissibilité, versions des PDF, historique, doublons suspects |
| GET | `/admin/records/{id}/history`, `/admin/records/{id}/duplicates` | personnel |
| POST | `/admin/records/{id}/start-review` | personnel |
| POST | `/admin/records/{id}/decision` | personnel, `{ "decision": "APPROVED" \| "REJECTED" \| "NEEDS_COMPLETION", "reason": "..." }` |
| POST | `/admin/records/{id}/cancel-approval` | SUPER_ADMIN, `{ "newStatus": "NEEDS_COMPLETION" \| "REJECTED", "reason": "..." }` |
| POST | `/admin/records/{id}/revise-decision` | SUPER_ADMIN |
| GET | `/admin/students`, `/admin/eligibility` (`q`, `program`, `specialty`, `year`, `eligibility`, `hasIncomplete`, `registered`) | personnel |
| GET | `/admin/students/{id}`, `/admin/students/{id}/eligibility` | personnel |
| POST | `/admin/students/import` | SUPER_ADMIN, CSV `matricule,first_name,last_name,email,program,specialty,academic_year` |
| GET, PUT | `/admin/settings/eligibility` | lecture personnel, modification SUPER_ADMIN |
| GET | `/admin/dashboard?program=&specialty=&year=` | personnel |
| GET | `/admin/reports/summary?from=&to=` | ADMIN |
| POST | `/admin/exports` | ADMIN, `{ "format": "PDF" \| "XLSX", "report": "ELIGIBILITY" \| "DOSSIERS", ... }` |
| POST, GET | `/admin/staff`, PATCH `/admin/staff/{id}/status` | SUPER_ADMIN |
| GET | `/admin/audit` | SUPER_ADMIN |

Les paramètres d'énumération acceptent les majuscules ou les minuscules (`type=internship`).

## Format des erreurs

```json
{
  "success": false,
  "error": {
    "code": "QUOTA_EXCEEDED",
    "message": "Limite atteinte : 3 dossiers de type certification occupent déjà toutes les places.",
    "details": []
  }
}
```

| Code HTTP | Cas |
|---|---|
| 400 | Requête mal formée |
| 401 | Non authentifié, identifiants invalides, compte verrouillé |
| 403 | Rôle insuffisant, compte non confirmé ou désactivé |
| 404 | Ressource introuvable ou non accessible |
| 409 | Quota atteint, doublon exact, transition de statut impossible, modification concurrente |
| 413 | Fichier trop volumineux |
| 415 | Fichier qui n'est pas un PDF valide |
| 422 | Données invalides, dossier incomplet, motif manquant, PDF avec contenu actif |
| 429 | Trop de tentatives |

## Sécurité

- Mots de passe et codes de confirmation hachés avec BCrypt.
- Contrôle d'accès objet par objet (protection IDOR) sur les dossiers et les documents.
- PDF vérifiés par extension, type MIME et signature `%PDF-`. Rejet des PDF contenant JavaScript, actions de lancement ou fichiers intégrés. Noms de fichiers assainis, stockage hors de la racine web sous un nom aléatoire, en-têtes `no-store` et `nosniff` au téléchargement.
- Chaque accès à un document est journalisé dans l'audit. Aucun contenu de fichier ni secret dans les logs.
- Pas de trace de pile dans les réponses.

## Tests et intégration continue

```bash
mvn verify
```

Scénario de bout en bout sur une instance lancée avec le profil `dev` (connexions, brouillons, contrôles PDF, soumissions, décisions, passage à Admissible, annulation, exports) :

```bash
./scripts/smoke-test.sh
```

Le workflow `.github/workflows/backend-ci.yml` compile, lance les tests, démarre l'application sur PostgreSQL (migrations et validation du schéma Hibernate), puis teste la connexion de l'étudiant de démonstration et son tableau de bord.

## Sauvegardes

```bash
DB_PASSWORD=... STORAGE_ROOT=/data/storage ./scripts/backup.sh
```

Le script produit un dump PostgreSQL et une archive des PDF, et supprime les sauvegardes de plus de 14 jours. À planifier chaque nuit avec cron sur le serveur de recette.

## Points à valider avec les équipes architecture

| Sujet | État actuel | Adaptation prévue |
|---|---|---|
| Authentification SIG (A1) | JWT émis par ce module | Remplacer `JwtDecoder` par celui du SIG (JWKS ou clé partagée) et mapper ses rôles dans `AccountJwtAuthenticationConverter` |
| Base étudiante (A2) | Table `students` alimentée par import CSV | Synchronisation avec le référentiel commun |
| Notifications (A3) | Notifications internes et courriel SMTP | Brancher le service commun dans `MailService` |
| Stockage | Disque local derrière l'interface `DocumentStorage` | Implémentation S3 ou MinIO si fournie par A4 |
