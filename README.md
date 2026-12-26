# E-Bank — microservices et demandes de crédit

Application de démonstration bancaire basée sur Spring Boot et Angular. Le projet ajoute au parcours comptes et chatbot une demande de crédit complète : dépôt authentifié depuis Angular ou Telegram, décision du conseiller, publication d’événements Kafka et notification du client.

## Modules

| Module | Fonction | Port |
|---|---|---:|
| [`discovery-service`](discovery-service) | Registre Eureka | 8761 |
| `gateway-service` | Entrée HTTP et routage Eureka | 9999 |
| `customer-service` | API clients et outils MCP | 8056 |
| `ebank-service` | API comptes et outils MCP | 8057 |
| `ebank-bot` | Chatbot Groq, MCP et parcours Telegram | 8058 |
| `credit-service` | Demandes de crédit, liaison Telegram et décisions | 8059 |
| `notification-service` | Consommation Kafka et notifications client idempotentes | 8060 |
| `angular-front` | Espace client et conseiller Angular | 4200 |
| `docker-compose.yml` | Kafka et Keycloak pour le développement local | 9092, 8180 |

## Fonctionnalités déjà présentes

- Consultation des clients et des comptes par les API REST, via la Gateway ou par les outils MCP du chatbot.
- Chatbot Groq en réponse complète (`/chat`) ou en flux (`/chatStream`), avec mémoire de conversation.
- Création d’un compte via l’assistant et consultation des comptes depuis Angular.
- Tests visuels historiques conservés : [tableau des comptes](docs/screenshots/angular-accounts-table.png), [ajout via chatbot](docs/screenshots/angular-account-created.png), [comptes d’un client](docs/screenshots/angular-customer-accounts.png) et [état Eureka](docs/screenshots/eureka-dashboard.png).

## Architecture

```mermaid
flowchart LR
  Client[Client Angular] -->|OIDC / OAuth2| Keycloak[Keycloak]
  Advisor[Conseiller Angular] -->|OIDC / OAuth2| Keycloak
  Client --> Gateway[Gateway :9999]
  Advisor --> Gateway
  Gateway --> Customer[customer-service :8056]
  Gateway --> Bank[ebank-service :8057]
  Gateway --> Credit[credit-service :8059]
  Gateway --> Notification[notification-service :8060]
  Telegram[Bot Telegram :8058] -->|MCP streamable HTTP + jeton partagé| Credit
  Telegram -->|MCP| Customer
  Telegram -->|MCP| Bank
  Credit --> CreditDB[(H2 crédit)]
  Credit -->|événements CREATED / DECIDED| Kafka[(Kafka)]
  Kafka --> Notification
  Notification --> NotificationDB[(H2 notifications)]
```

Les API REST des comptes, des clients, du chatbot, du crédit et des notifications vérifient les jetons OAuth2 et les rôles `CLIENT` / `ADVISOR` côté serveur. Un client ne reçoit que ses propres demandes et notifications. Les appels MCP internes du bot utilisent `X-MCP-Token`; les appels Feign du service comptes propagent le jeton client ou ce jeton interne. Le bot associe un identifiant Telegram à un compte E-Bank avec un code temporaire à usage unique. Il ne transmet une demande au service de crédit qu’après un récapitulatif et une confirmation explicite. Kafka utilise la référence de la demande comme clé. Les événements sont publiés après validation de la transaction de base de données. Le service notifications ignore un événement déjà traité grâce à son identifiant unique.

## Prérequis

- JDK 21
- Node.js et npm
- Docker Desktop démarré
- Une clé Groq pour les échanges avec le chatbot
- Un bot Telegram et son jeton si le canal Telegram doit être testé

## Démarrage sous Windows PowerShell

Ouvre un terminal PowerShell par service Java. Depuis la racine du dépôt, démarre d’abord Kafka et Keycloak :

```powershell
docker compose up -d
docker compose ps
```

Keycloak importe automatiquement le realm `ebank` depuis `infra/keycloak/import/ebank-realm.json`.

### Comptes de démonstration locaux

| Rôle | Identifiant | Mot de passe |
|---|---|---|
| Client 1 | `client1` | `Client123!` |
| Client 2 | `client2` | `Client123!` |
| Conseiller | `advisor1` | `Advisor123!` |

Pour la console Keycloak locale, le compte administrateur initial est `admin` / `admin`.

Ces comptes sont uniquement destinés à la démonstration locale.

### Services backend

Lance chaque commande dans un terminal séparé, à la racine du dépôt, et laisse les terminaux ouverts.

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f discovery-service\pom.xml spring-boot:run
```

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f customer-service\pom.xml spring-boot:run
```

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f ebank-service\pom.xml spring-boot:run
```

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
$env:CREDIT_MCP_SHARED_SECRET = "dev-credit-mcp-secret"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f credit-service\pom.xml spring-boot:run
```

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f notification-service\pom.xml spring-boot:run
```

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f gateway-service\pom.xml spring-boot:run
```

Dans le terminal du bot, la valeur `CREDIT_MCP_SHARED_SECRET` doit être la même que pour `credit-service` :

```powershell
$env:CREDIT_MCP_SHARED_SECRET = "dev-credit-mcp-secret"
$env:GROQ_API_KEY = "<ta-cle-groq>"
# Facultatif : requis seulement pour enregistrer le bot Telegram réel
$env:TELEGRAM_TOKEN = "<ton-token-telegram>"
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f ebank-bot\pom.xml spring-boot:run
```

Ne remplace pas les exemples de secrets dans les fichiers suivis par Git. Le service de crédit et le bot partagent seulement le secret MCP local configuré ci-dessus.

### Interface Angular

Dans un terminal séparé :

```powershell
Set-Location .\angular-front
npm.cmd ci
npm.cmd start
```

Ouvre [http://localhost:4200](http://localhost:4200). L’interface redirige vers Keycloak. Le tableau Eureka est disponible sur [http://localhost:8761](http://localhost:8761), la console d’administration Keycloak sur [http://localhost:8180/admin/master/console](http://localhost:8180/admin/master/console) et Swagger crédit sur [http://localhost:8059/swagger-ui.html](http://localhost:8059/swagger-ui.html).

Pour arrêter les services locaux, utilise `Ctrl+C` dans chaque terminal Java puis :

```powershell
docker compose down
```

Cette commande conserve le volume Kafka. Pour supprimer les données Kafka de démonstration, il faut ensuite supprimer explicitement le volume `ebank-ms-app_kafka-data`.

## Parcours de démonstration

1. Connecte-toi avec `client1`, ouvre **Mes crédits** et dépose une demande depuis Angular.
2. Dans la même page, génère un code de liaison Telegram. Envoie `/link CODE` au bot Telegram.
3. Envoie `/credit`, puis saisis le montant et la durée. Vérifie le récapitulatif et réponds `CONFIRMER`. La demande Telegram apparaît dans le même historique avec une référence distincte.
4. Refais `/credit`, saisis les valeurs, puis envoie `/cancel` avant la confirmation. L’historique ne doit pas contenir cette demande.
5. Connecte-toi comme `advisor1`, ouvre **Conseiller**, filtre par dates, puis accepte ou refuse une demande Telegram. Pour un refus, un motif est obligatoire.
6. Reconnecte-toi comme `client1`. Vérifie le statut et la notification créée après le traitement Kafka.
7. Connecte-toi comme `client2`. Vérifie que les demandes de `client1` ne figurent pas dans son espace.
8. Essaie d’ouvrir `/advisor` avec `client1`, puis d’appeler une route de décision avec son jeton : l’interface doit refuser l’accès et l’API doit répondre `403`.
9. Pour tester la reprise Kafka, arrête `notification-service`, décide une demande, puis redémarre le consommateur. La notification doit être créée à partir de l’événement conservé dans Kafka. Republier le même événement avec le même `eventId` ne doit pas créer une deuxième notification.

Le scénario Telegram est aussi l’extension choisie du sujet : suivi d’une demande Telegram via les outils MCP.

## Tests et vérifications

À la racine du dépôt, exécute les tests Java module par module :

```powershell
$repo = Join-Path $env:USERPROFILE ".m2\repository"
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f discovery-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f customer-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f ebank-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f credit-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f notification-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f gateway-service\pom.xml test
.\mvnw.cmd "-Dmaven.repo.local=$repo" -f ebank-bot\pom.xml test
```

Pour vérifier Angular :

```powershell
Set-Location .\angular-front
npm.cmd ci
npm.cmd run build
npm.cmd test -- --watch=false
```

Le build Angular peut afficher un avertissement de budget de bundle initial, car le budget existant est de 500 kB. Ce n’est pas une erreur de compilation.

## Captures pour le rapport

Les anciennes captures du parcours comptes et chatbot sont conservées dans `docs/screenshots/`. Pour la partie complémentaire, réalise les captures après avoir lancé l’environnement et enregistre-les dans ce dossier :

| Capture conseillée | Ce qu’elle doit montrer |
|---|---|
| `keycloak-login.png` | Page de connexion et compte de démonstration |
| `credit-angular-pending.png` | Formulaire et demande Angular en attente avec sa référence |
| `telegram-link-code.png` | Code temporaire affiché dans l’espace client |
| `telegram-credit-confirmed.png` | Récapitulatif Telegram puis confirmation et référence créée |
| `telegram-credit-cancelled.png` | Conversation annulée et historique sans demande supplémentaire |
| `advisor-dashboard-filter.png` | Compteurs, délai moyen et période sélectionnée |
| `advisor-telegram-decision.png` | Demande Telegram traitée par le conseiller |
| `client-credit-notification.png` | Statut final et notification visible par le client |
| `client-role-denied.png` | Client refusé sur la page conseiller |
| `kafka-notification-replay.png` | Notification après redémarrage du consommateur et absence de doublon |

Ne capture pas de jeton OAuth2 ou de secret Groq/Telegram dans le navigateur ou le terminal.

## Endpoints utiles

| Usage | URL |
|---|---|
| Eureka | `http://localhost:8761` |
| Gateway | `http://localhost:9999` |
| Comptes via Gateway | `http://localhost:9999/EBANK-SERVICE/accounts` |
| Clients via Gateway | `http://localhost:9999/CUSTOMER-SERVICE/customers` |
| Demandes client via Gateway | `http://localhost:9999/CREDIT-SERVICE/credit-requests/mine` |
| Tableau conseiller | `http://localhost:9999/CREDIT-SERVICE/credit-requests/advisor/dashboard` |
| Notifications client | `http://localhost:9999/NOTIFICATION-SERVICE/notifications/mine` |
| Swagger crédit | `http://localhost:8059/swagger-ui.html` |
| MCP crédit | `http://localhost:8059/mcp` |
| Bot HTTP | `http://localhost:8058/chat?query=Bonjour&conversationId=demo` |
| Interface Angular | `http://localhost:4200` |
