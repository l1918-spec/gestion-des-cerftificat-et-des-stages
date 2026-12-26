<img src="public/assets/estin-logo.png" width="136" alt="ESTIN">

# ESTIN-Master

Interface web en français pour le dépôt et le suivi des certifications et des stages des étudiants de l’ESTIN. L’espace administratif permet d’examiner les justificatifs et de communiquer une décision. Ce dépôt contient le frontend Next.js uniquement. Le backend et l’intégration au SIG ESTIN sont prévus dans un dépôt séparé.

## Aperçu de l’application

![Tableau de bord étudiant présentant l’admissibilité au master, les quotas et les dossiers](docs/screenshots/tableau-de-bord.png)

Dans cet exemple, trois dossiers sont déjà validés. L’étudiante peut suivre les dossiers encore en examen depuis la même vue.

<details>
<summary>Voir la connexion et le dépôt d’un stage</summary>

### Connexion

![Formulaire de connexion avec e-mail institutionnel, mot de passe et option Google désactivée](docs/screenshots/connexion.png)

### Dépôt d’un stage

![Formulaire de stage avec les informations sur l’organisme et les trois justificatifs PDF demandés](docs/screenshots/depot-stage.png)

</details>

<details>
<summary>Voir la file d’examen et la décision administrative</summary>

### File d’examen

![File administrative filtrable par étudiant, type de dossier et statut](docs/screenshots/file-examen.png)

### Examen d’un dossier

![Détail du stage avec sélection du justificatif, actions de décision et historique daté](docs/screenshots/decision.png)

</details>

## Démarrage local

Prérequis de Next.js : Node.js 20.9 ou ultérieur et npm. Le projet a été vérifié avec Node.js 24.20.0.

```sh
git clone https://github.com/hamdaouituka/ESTIN-Master.git
cd ESTIN-Master
npm ci
npm run dev
```

Ouvrir [http://localhost:3000](http://localhost:3000). Dans le projet de travail, ce dépôt Git correspond au dossier `estin-master/website`. Après clonage, les fichiers de l’application se trouvent directement à la racine du dépôt.

### Configuration

Créer `.env.local` à partir de `.env.example` pour modifier les valeurs locales. Redémarrer le serveur de développement après une modification.

| Variable                      | Valeur par défaut | Effet                                                                                                                                  |
| ----------------------------- | ----------------- | -------------------------------------------------------------------------------------------------------------------------------------- |
| `NEXT_PUBLIC_ESTIN_TEST_MODE` | `false`           | Avec `true`, active la connexion fictive et le changement d’espace via le profil. La valeur est intégrée au bundle à la compilation.   |
| `ESTIN_SITE_URL`              | Non définie       | Origine HTTPS du frontend déployé. Configure l’URL Open Graph et l’adresse du sitemap dans robots.txt. À définir avant la compilation. |

### Essayer la démonstration

1. Définir `NEXT_PUBLIC_ESTIN_TEST_MODE=true` dans `.env.local`.
2. Ouvrir `/connexion` et saisir une adresse fictive telle que `demo@estin.dz` et un mot de passe fictif quelconque.
3. Dans l’espace étudiant, consulter le tableau de bord, enregistrer un brouillon ou soumettre un dossier accompagné de PDF.
4. Ouvrir le menu du profil pour passer à l’espace administratif. Rechercher un dossier, sélectionner un justificatif et rendre une décision.
5. Revenir à l’espace étudiant depuis le même menu pour visualiser la décision et son effet sur l’admissibilité.

Le rôle de démonstration est conservé dans le stockage de session de l’onglet. Les dossiers, les décisions et les fichiers sélectionnés restent en mémoire pendant la navigation dans les espaces. Leur état revient aux données d’exemple après un rechargement ou une déconnexion. La saisie du mot de passe est fictive et ne déclenche aucun envoi. La connexion institutionnelle et Google attendent l’intégration au SIG.

## Routes

| URL                                | Écran                                                | Accès                                                                                        |
| ---------------------------------- | ---------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| `/`                                | Redirection selon la session                         | Visiteur → `/connexion`, étudiant → `/etudiant`, personnel administratif → `/administration` |
| `/connexion`                       | Connexion institutionnelle et bouton Google          | Public, hors indexation                                                                      |
| `/etudiant`                        | Tableau de bord, dossiers et admissibilité           | Rôle étudiant de démonstration                                                               |
| `/etudiant/certifications/nouveau` | Dépôt d’une certification                            | Rôle étudiant de démonstration                                                               |
| `/etudiant/stages/nouveau`         | Dépôt d’un stage                                     | Rôle étudiant de démonstration                                                               |
| `/administration`                  | File d’examen et filtres                             | Rôle administratif de démonstration                                                          |
| `/administration/dossiers/[id]`    | Justificatifs, décision et historique daté           | Rôle administratif de démonstration                                                          |
| `/robots.txt`                      | Directives relatives à l’exploration                 | Public                                                                                       |
| `/sitemap.xml`                     | Sitemap vide (toutes les pages sont hors indexation) | Public                                                                                       |

Les deux routes de dépôt acceptent `?dossier=<id>` pour reprendre un brouillon ou corriger un dossier. Les contrôles de rôle sont exécutés dans le navigateur pour la démonstration. Le futur backend devra authentifier les utilisateurs et vérifier leurs autorisations pour chaque opération.

## Parcours et règles de démonstration

```mermaid
flowchart TD
    F["Formulaire étudiant"] -->|Enregistrer| B["Brouillon"]
    B -->|Reprendre| F
    F -->|Soumettre| S["Soumis pour validation"]
    S --> E["Examen administratif"]
    E -->|Valider| V["Validé"]
    E -->|Demander une correction| C["À compléter"]
    C -->|Corriger et soumettre| S
    E -->|Refuser| R["Refusé"]
    V --> A["Recalcul de l’admissibilité"]
    R --> Q["Place libérée dans le quota"]
```

- Les certifications exigent un certificat officiel. Les stages exigent une attestation, une convention et un rapport. Le formulaire de soumission vérifie les champs obligatoires, les PDF, l’ordre des dates de stage et les doublons parmi les dossiers actifs du même type.
- Le quota est de trois dossiers actifs par type. Les brouillons et les refus ne consomment aucune place. La resoumission d’un dossier à compléter utilise la place du dossier existant.
- L’espace administratif permet de valider, de demander une correction ou de refuser un dossier. Un motif est requis pour demander une correction ou refuser un dossier. Les changements de statut alimentent l’historique daté.
- L’admissibilité affichée dans la démonstration est calculée à partir de quatre dossiers validés au total. Le tableau de bord présente aussi les volumes de certifications et de stages.

## Architecture du frontend

```mermaid
flowchart TD
    Routes["Routes Next.js · App Router"] --> Public["Entrée selon la session et connexion"]
    Routes --> Workspace["Layout partagé des espaces"]
    Workspace --> Student["Tableau de bord et formulaires"]
    Workspace --> Admin["File et examen des dossiers"]
    Student --> UI["Composants et contrôles partagés"]
    Admin --> UI
    UI --> Tokens["Styles et tokens de design"]
    Workspace --> State["Contexte React · dossiers en mémoire"]
    Workspace --> Role["Session de l’onglet · rôle de démonstration"]
```

```text
public/
  assets/                     Logo, favicon, avatars et marque Google
  fonts/                      DM Sans en WOFF2 et licence OFL
src/
  app/
    (workspace)/              Layout partagé et contrôle du rôle de démonstration
      administration/         File et dossier dynamique
      etudiant/                Tableau de bord et formulaires de dépôt
    connexion/                Page de connexion
    globals.css                Styles, compositions et états interactifs
    tokens.css                 Couleurs, espacements, rayons, typographie et mouvement
    layout.tsx                  Langue, métadonnées et styles partagés
    page.tsx                    Redirection selon la session
    robots.ts                   Directives d’exploration
    sitemap.ts                  Plan du site public
  components/                 Composants réutilisables et écrans par rôle
  lib/                        Types, données fictives, règles et session de test
  utils/                      Fonctions de date
```

L’App Router sépare les écrans en fichiers `page.tsx` et utilise les layouts pour les éléments communs. Les formulaires, sélecteurs et parcours de démonstration sont des composants clients. `workspace-context.tsx` maintient les dossiers en mémoire et expose les opérations d’écriture. `dossiers.ts` centralise les champs, pièces, statuts et règles de démonstration.

Le système de design suit les principes d’Atomic Design. Les fondations sont définies dans `src/app/tokens.css` et les composants réutilisables se trouvent dans `src/components/ui.tsx` et `src/components/pickers.tsx`. Les écrans assemblent ces composants en formulaires, tableaux et panneaux. DM Sans est servie localement. Le bleu principal est `#207DFE`, le bleu secondaire `#42638D` et le navy `#102B50`. Les boutons utilisent des transitions de couleur sans changement de taille et affichent leur anneau de focus à la navigation clavier.

- [Système de design ESTIN-Master dans Figma](https://www.figma.com/design/mtlNL7cqMErQC3mMz4QHn1/Untitled?node-id=0-1)
- [Arborescence et parcours dans FigJam](https://www.figma.com/board/h3HWu0jR5mRGQOWBGLw92W/Brainstorming?node-id=0-1)

Les formulaires affichent les messages de validation en français avec le composant partagé `FormError`. Les champs concernés exposent leur état et le message associé aux lecteurs d’écran. Un brouillon peut être enregistré avec des champs obligatoires vides.

## Compilation et vérification

```sh
npm ci
npm run build
npm run start -- --hostname 127.0.0.1 --port 3000
```

`npm run build` compile les routes et vérifie les types TypeScript. Pour reproduire la mesure Lighthouse locale, démarrer cette version de production, puis exécuter les commandes suivantes depuis un autre terminal avec Chrome installé.

```sh
npx --yes lighthouse http://127.0.0.1:3000/connexion --only-categories=performance --output=json --output-path=./lighthouse-login.json --chrome-flags=--headless
```

Dernière mesure locale avec Lighthouse 13.6.0, catégorie Performance uniquement : **100/100** sur la page de connexion avec un LCP de **0,8 s**.

La mesure utilise le profil mobile par défaut. Le résultat dépend du navigateur et de la machine. Les rapports JSON sont des fichiers de vérification locaux.

Pour une vérification fonctionnelle, tester la connexion fictive, le changement de rôle, la reprise d’un brouillon, la sélection d’un PDF et une décision administrative. Vérifier que les données évoluent dans le tableau de bord après une décision et reviennent à l’état initial après rechargement.

## Référencement et déploiement

- Le site dispose d’un titre, d’une description, de métadonnées Open Graph et d’un favicon ESTIN. Le document déclare la langue française.
- Toutes les pages émettent `noindex, nofollow`. Le sitemap est vide.
- Déployer le frontend sur un hébergement compatible Next.js. Laisser `NEXT_PUBLIC_ESTIN_TEST_MODE` désactivé pour un déploiement public.
- Les routes de pages dynamiques sont rendues par Next.js. Il n’existe aucune route `/api` dans ce dépôt. L’authentification, les autorisations, le stockage des pièces et la persistance relèvent du futur backend.

## Licence des polices

La police DM Sans est distribuée sous la SIL Open Font License. Voir `public/fonts/OFL.txt`.
