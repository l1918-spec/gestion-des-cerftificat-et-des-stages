# Intégration avec l'authentification du SIG ESTIN

Le module fonctionne seul avec ses propres comptes et jetons. Quand l'équipe A1 fournit le service d'authentification commun, il suffit de le déclarer par configuration, sans modifier le code.

## Activation

| Variable | Rôle | Exemple |
|---|---|---|
| `SIG_JWK_SET_URI` | Adresse des clés publiques du SIG. Vide = intégration désactivée | `https://auth.sig.estin.dz/.well-known/jwks.json` |
| `SIG_ISSUER` | Émetteur attendu dans les jetons du SIG (recommandé) | `https://auth.sig.estin.dz` |
| `SIG_EMAIL_CLAIM` | Claim qui contient l'adresse institutionnelle | `email` |
| `SIG_AUTO_PROVISION_STUDENTS` | Crée automatiquement le compte d'un étudiant connu à sa première connexion | `true` |

## Fonctionnement

| Étape | Comportement |
|---|---|
| Jeton reçu | Le module essaie d'abord sa propre clé, puis les clés publiques du SIG |
| Jeton du SIG | L'adresse du claim configuré doit se terminer par @estin.dz |
| Compte existant | Le compte local portant cette adresse est utilisé, avec son rôle |
| Étudiant inconnu du module | Si l'adresse existe dans la base étudiante, un compte étudiant actif est créé et lié à son dossier, puis tracé dans l'audit |
| Personnel | Les comptes examinateur et administrateur doivent exister dans le module (`POST /api/v1/admin/staff`) |
| Compte désactivé | Accès refusé (401) |

Les jetons émis par le module restent acceptés en parallèle, ce qui permet une migration progressive.

## Points à obtenir de l'équipe A1

1. L'URL JWKS et l'émetteur (`iss`) de leurs jetons.
2. Le nom du claim qui contient l'adresse institutionnelle.
3. L'algorithme de signature (RS256 attendu).
