# TicketFlow — Musique marocaine

Cette mise à jour concerne le frontend Angular du fichier TicketFlow-Angular-Redesign.zip précédemment installé. Elle ne modifie pas les microservices Java, MySQL, Docker Compose, les paramètres Keycloak, les routes Angular ni les dépendances npm.

## Installation (Windows, PowerShell)

1. Arrêtez le serveur Angular avec Ctrl+C.
2. Ouvrez un terminal dans le dossier racine ticketflow.
3. Téléchargez le ZIP dans Téléchargements.
4. Exécutez :

```powershell
$zip = "$env:USERPROFILE\Downloads\TicketFlow-Musique-Marocaine.zip"
$extract = Join-Path $env:TEMP ("TicketFlow-Music-" + (Get-Date -Format yyyyMMdd-HHmmss))
$backup = "$env:USERPROFILE\Desktop\TicketFlow-frontend-backup-$(Get-Date -Format yyyyMMdd-HHmmss)"

New-Item -ItemType Directory -Path $backup -ErrorAction Stop | Out-Null
Copy-Item .\frontend-angular\src "$backup\src" -Recurse -ErrorAction Stop
Copy-Item .\frontend-angular\public "$backup\public" -Recurse -ErrorAction Stop
Expand-Archive -Path $zip -DestinationPath $extract -ErrorAction Stop
Copy-Item "$extract\frontend-angular\*" .\frontend-angular -Recurse -Force -ErrorAction Stop

cd frontend-angular
npm run build
npm start
```

Le script npm start du redesign précédent utilise le port 5173. Si les dépendances ne sont pas installées, utiliser npm ci.

Si vous avez modifié les fichiers portal.ts, portal.html, portal.css ou app.html depuis l'installation précédente, comparez les fichiers avant de remplacer vos modifications (le dossier de sauvegarde permet de les retrouver).

## Vérifier

- Accueil : http://localhost:5173/
- Catalogue : http://localhost:5173/events
- Cliquer sur les quatre univers Rap, Chaâbi, Gnaoua et Pop.
- Rechercher par mot-clé, ville puis genre, et modifier le tri.
- Vérifier que le catalogue affiche les événements de l'API, avec les prix en MAD.
- Se connecter avec le compte de test déjà configuré et vérifier ses réservations, billets et notifications.
- Vérifier l'accès avec le compte administrateur.
- Aucun événement ni artiste n'est créé par cette mise à jour : si le catalogue est vide, il faut publier un concert depuis l'espace admin.

## Choix et limites

Le modèle Event actuel n'expose pas de champ genre ni d'image. Les univers sont donc déduits uniquement de mots explicites du nom ou de la description (par exemple « concert rap », « soirée chaâbi »). Sans mot reconnaissable, l'événement reste dans « Genre non précisé ». Les visuels représentent des ambiances musicales fictives, pas des artistes annoncés. Les filtres ville/lieu utilisent les lieux réellement présents dans l'API.

La compilation Angular complète doit être exécutée sur la machine locale ; les dépendances npm n'étaient pas disponibles dans l'environnement de préparation. La fonction de classement a été testée séparément et les sections de gestion ont été conservées.

## Git (après vérification uniquement)

Depuis la racine du dépôt, sur main :

```powershell
git status
git add frontend-angular
git diff --cached --stat
git commit -m "feat(frontend): adapt TicketFlow to Moroccan live music"
git push origin main
```

Ne pas ajouter les jetons, mots de passe ou fichiers Postman privés au commit.
