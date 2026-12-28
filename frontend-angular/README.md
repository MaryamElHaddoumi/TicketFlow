# TicketFlow — frontend Angular redesign

Frontend Angular 21 basé sur le projet TicketFlow fourni le 26 décembre 2026.
L'archive ne contient ni backend, ni node_modules, ni secrets, ni données de test.
Elle reprend le CRUD Customer et ajoute l'accueil, le catalogue, les détails, la réservation,
les listes de paiements, tickets, notifications et profil, ainsi que la console d'administration.

## Installer sur Windows

Arrêter l'ancien serveur Angular avec Ctrl+C. Sauvegarder le frontend existant avant
de copier/remplacer son contenu avec le dossier frontend-angular de cette archive.
Ne pas supprimer les fichiers des autres services du dépôt.

Depuis le nouveau dossier frontend-angular :

    npm ci
    npm run build
    npm start

Adresse : http://localhost:5173
Depuis la racine du dépôt, lancer Docker si nécessaire :
    docker compose --env-file .env.example -f infra/docker-compose.yml up -d

## Keycloak

Le frontend utilise le client public ticketflow-app, realm ticketflow, URL http://localhost:8190,
et le flux Authorization Code avec PKCE S256 via keycloak-js.
Le port 5173 a été choisi parce que le realm de l'archive l'autorise déjà.
Vérifier que le client Keycloak dispose de Standard Flow activé, Valid Redirect URIs
http://localhost:5173/* et Web Origins http://localhost:5173.
Aucun mot de passe de test n'est inscrit dans les fichiers.
Les appels relatifs /api/... passent par le proxy Angular vers http://localhost:8080.
Si une autre application (React notamment) utilise 5173, l'arrêter avant de démarrer Angular.
Ne pas désactiver la sécurité du backend pour corriger une erreur 401 ou 403.

Les gardes Angular évitent la navigation non autorisée, mais ne remplacent pas les vérifications
d'autorisation côté backend. Les rôles et les données proviennent des services existants.

## Validation

- npm run build
- npm test -- --watch=false
- Ouvrir la page d'accueil puis se connecter comme utilisateur et administrateur.
- Vérifier le chargement des événements, des clients, des réservations et des notifications.
- Créer une réservation de test et utiliser le paiement simulé. Vérifier les états réels.
- Vérifier les tickets et notifications effectivement reçus dans les microservices.

Le design et les routes ont été préparés à partir du code d'une archive antérieure à
la version en cours d'exécution sur Windows. L'accès npm étant indisponible dans
l'environnement de création, la compilation Angular et le test live n'ont pas été exécutés ici.
En particulier les éventuelles différences de contrats API ou de configuration Keycloak
doivent être vérifiées sur le dépôt courant.
Le paiement simulé peut rester en attente si la logique backend ne propage pas la confirmation.
Le frontend ne force pas l'état de la réservation.
Les billets affichent le code réel; l'affichage QR est à ajouter/valider séparément.
Le profil est en lecture seule.
