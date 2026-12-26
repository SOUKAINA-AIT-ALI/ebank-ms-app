# E-Bank Microservices

Application bancaire de démonstration construite autour de microservices Spring Boot. Elle expose les services clients et comptes bancaires via une API REST et une Gateway, utilise Eureka pour la découverte des services, et propose un chatbot Spring AI connecté aux services bancaires par MCP. Une interface Angular permet de consulter les comptes et d’interroger le chatbot.

## Architecture du projet

| Module | Rôle | Port |
|---|---|---:|
| `discovery-service` | Registre Eureka pour l’enregistrement et la découverte des services | `8761` |
| `gateway-service` | Point d’entrée HTTP et routage vers les services découverts | `9999` |
| `customer-service` | API clients, données H2 et outils MCP de consultation/enregistrement des clients | `8056` |
| `ebank-service` | API des comptes bancaires, données H2 et outils MCP liés aux comptes | `8057` |
| `ebank-bot` | API du chatbot Spring AI, intégration Groq et client MCP | `8058` |
| `angular-front` | Interface web Angular pour les comptes bancaires et le chatbot | `4200` |

Les captures Eureka jointes montrent les quatre services applicatifs (`CUSTOMER-SERVICE`, `EBANK-BOT`, `EBANK-SERVICE` et `GATEWAY-SERVICE`) avec le statut **UP**. Le serveur Eureka est accessible séparément sur le port `8761`.

## Technologies utilisées

### Backend

- Java 21
- Spring Boot 4.1.1
- Spring Cloud 2025.1.3 : Eureka Client, Gateway et LoadBalancer
- Spring AI 2.0.x : 2.0.2 dans `ebank-bot`, 2.0.3 dans les services clients et comptes
- Model Context Protocol (MCP) via HTTP streamable
- Groq via l’API compatible OpenAI (`openai/gpt-oss-120b` par défaut)
- H2 pour les bases en mémoire des services clients et comptes
- Springdoc OpenAPI / Swagger UI

### Frontend
[discovery-service](discovery-service)

- Angular 21
- TypeScript et RxJS
- Bootstrap 5 et Bootstrap Icons
- `ngx-markdown` pour l’affichage des réponses Markdown du chatbot

## Installation et lancement

### Prérequis

- JDK 21
- Node.js et npm
- Une clé API Groq valide pour utiliser le chatbot

Le projet contient `mvnw.cmd` à la racine. Les commandes ci-dessous sont prévues pour PowerShell sous Windows. Lance chaque service backend dans un terminal séparé, dans l’ordre indiqué, afin que les dépendances et l’enregistrement Eureka soient disponibles.

### Backend

Depuis la racine du dépôt, lance successivement :

```powershell
.\mvnw.cmd -f discovery-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f customer-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f ebank-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f gateway-service\pom.xml spring-boot:run
```

Avant de démarrer `ebank-bot`, définis la variable d’environnement `GROQ_API_KEY` avec ta clé Groq. Par exemple, dans le terminal PowerShell qui servira à lancer le bot :

```powershell
$env:GROQ_API_KEY = "<ta-cle-groq>"
.\mvnw.cmd -f ebank-bot\pom.xml spring-boot:run
```

Ne remplace pas le placeholder par ta clé dans ce README ou dans un fichier suivi par Git. `TELEGRAM_TOKEN` est facultatif pour l’API web ; il est requis uniquement pour enregistrer le bot Telegram. Le modèle peut être remplacé avec la variable optionnelle `GROQ_MODEL`.

### Frontend

Dans un nouveau terminal :

```powershell
cd angular-front
npm install
npm start
```

Ouvre ensuite [http://localhost:4200](http://localhost:4200). Le script `npm start` lance `ng serve`.

## 🧪 Guide de test et validation

Les résultats ci-dessous sont ceux visibles dans le document de captures fourni, daté de décembre 2026. Ils décrivent le jeu de données de démonstration utilisé pendant ces essais ; les UUID et dates de création changent selon les exécutions.

### Test 1 — Eureka

Ouvre le tableau de bord à [http://localhost:8761](http://localhost:8761). La capture montre les six microservices suivants enregistrés avec le statut **UP** :

| Service enregistré | Statut observé | Instance / port |
|---|---|---:|
| `CREDIT-SERVICE` | UP (1 instance) | `8059` |
| `CUSTOMER-SERVICE` | UP (1 instance) | `8056` |
| `EBANK-BOT` | UP (1 instance) | `8058` |
| `EBANK-SERVICE` | UP (1 instance) | `8057` |
| `GATEWAY-SERVICE` | UP (1 instance) | `9999` |
| `NOTIFICATION-SERVICE` | UP (1 instance) | `8060` |

`discovery-service` héberge Eureka sur le port `8761` ; il est le registre et n’apparaît pas comme instance cliente dans le tableau de la capture.

![Tableau de bord Eureka avec les six microservices enregistrés UP](docs/screenshots/eureka-final.png)

*Capture du tableau de bord Eureka montrant les six microservices enregistrés et opérationnels.*

### Test 2 — API du chatbot avec Swagger

Ouvre Swagger UI à [http://localhost:8058/swagger-ui.html](http://localhost:8058/swagger-ui.html), puis utilise `GET /chat`. Renseigne `conversationId=default` pour conserver le même fil de conversation.

| Requête testée (`query`) | Résultat observé dans Swagger |
|---|---|
| `Combien de clients existe-t-il ?` | HTTP `200` — « Il y a **3 clients** enregistrés dans le système. » |
| `Donne-moi la liste des clients.` | HTTP `200` — tableau Markdown avec 3 clients et les colonnes `ID`, `Nom` et `Adresse e-mail`. Les valeurs personnelles du jeu de test ne sont pas reproduites ici. |
| `Quels comptes appartiennent au client numéro 1 ?` | HTTP `200` — le bot identifie le client 1 et présente les 5 comptes associés visibles lors de cet essai, avec leur ID, type, solde et date de création. |
| `Liste des comptes bancaires` | HTTP `200` — le bot retourne la liste des comptes présents, avec leur type, solde, identifiant client et date de création. |

Résultat de la requête de comptage des clients dans Swagger :

![Réponse Swagger indiquant trois clients enregistrés](docs/screenshots/swagger-client-count.png)

Résultat de la consultation des comptes du client 1 :

![Réponse Swagger listant les comptes du client 1](docs/screenshots/swagger-customer-accounts.png)

Les services exposent aussi leurs endpoints OpenAPI : clients sur `http://localhost:8056/swagger-ui.html`, comptes sur `http://localhost:8057/swagger-ui.html` et chatbot sur `http://localhost:8058/swagger-ui.html`.

### Test 3 — Interfaces Angular (nouveau design)

Connecte-toi avec `client1` pour les pages client. Les captures ci-dessous montrent les écrans actuels, avec la nouvelle navigation bleu nuit et les cartes de synthèse.

#### Comptes — `http://localhost:4200/accounts`

Le tableau de bord affiche le nombre de comptes, le solde cumulé, le nombre de comptes courants et le détail de chaque compte (solde, date, type et client).

![Nouvelle interface des comptes avec résumé et tableau bancaire](docs/screenshots/ui-comptes-final.png)

#### Mes crédits — `http://localhost:4200/credits`

Le client peut déposer une demande, générer un code de liaison Telegram, consulter les demandes déposées par le site ou Telegram et lire les décisions et notifications du conseiller. Le scénario de démonstration illustré comprend six demandes et six notifications.

![Nouvelle interface des demandes de crédit et notifications client](docs/screenshots/credit-demo-client-history-notifications.png)

#### Assistant — `http://localhost:4200/bot`

Saisis une question dans le champ, par exemple « Comment utiliser un compte courant ? ». Les suggestions remplissent aussi le champ et l’assistant affiche sa réponse dans la carte de conversation.

![Nouvelle interface de l’assistant avec une réponse affichée](docs/screenshots/ui-assistant-final.png)

#### Conseiller — `http://localhost:4200/advisor`

Connecte-toi avec `advisor1`. Le tableau de bord résume les demandes en attente, acceptées et refusées; le filtre permet de limiter les résultats par date. Pour refuser une demande, saisis d’abord un motif, puis clique sur **Refuser**. **Accepter** enregistre directement la décision.

![Espace conseiller avec les demandes en attente et les actions de décision](docs/screenshots/credit-demo-advisor-pending.png)

Après traitement de deux demandes par acceptation et deux par refus, le client voit les notifications correspondantes dans **Mes crédits**.

![Espace conseiller après les décisions de démonstration](docs/screenshots/credit-demo-advisor-final.png)
## Endpoints API principaux

| Usage | URL |
|---|---|
| Tableau de bord Eureka | [http://localhost:8761](http://localhost:8761) |
| Gateway | [http://localhost:9999](http://localhost:9999) |
| Liste des clients via la Gateway | [http://localhost:9999/CUSTOMER-SERVICE/customers](http://localhost:9999/CUSTOMER-SERVICE/customers) |
| Liste des comptes via la Gateway | [http://localhost:9999/EBANK-SERVICE/accounts](http://localhost:9999/EBANK-SERVICE/accounts) |
| Chatbot — réponse complète | `GET http://localhost:8058/chat?query=<question>&conversationId=default` |
| Chatbot — réponse en flux | `GET http://localhost:8058/chatStream?query=<question>&conversationId=default` |
| Swagger UI du chatbot | [http://localhost:8058/swagger-ui.html](http://localhost:8058/swagger-ui.html) |
| Interface Angular | [http://localhost:4200](http://localhost:4200) |

Les serveurs MCP des services clients et comptes sont configurés respectivement sur `http://localhost:8056/mcp` et `http://localhost:8057/mcp` pour l’usage interne du chatbot.

## Parcours de crédit, Telegram et notifications

Le complément du projet ajoute le dépôt de demandes de crédit par Angular et Telegram, l’espace de décision conseiller et les notifications Kafka.

### Comptes de démonstration

| Rôle | Identifiant | Mot de passe |
|---|---|---|
| Client | `client1` | `Client123!` |
| Second client | `client2` | `Client123!` |
| Conseiller | `advisor1` | `Advisor123!` |

### Lancer les services du complément

Docker Desktop doit être démarré. Depuis la racine du dépôt, lance Kafka et Keycloak une seule fois :

```powershell
docker compose up -d
docker compose ps
```

Garde Eureka, la Gateway, les services clients et comptes déjà lancés. Dans un terminal séparé pour chaque service, lance :

```powershell
.\mvnw.cmd -f credit-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f notification-service\pom.xml spring-boot:run
```

Pour le bot, définis les variables dans le terminal qui le démarre. Ne place pas les clés dans un fichier suivi par Git :

```powershell
$env:GROQ_API_KEY = "<ta-cle-groq>"
$env:TELEGRAM_TOKEN = "<ton-token-botfather>"
.\mvnw.cmd -f ebank-bot\pom.xml spring-boot:run
```

Le jeton Telegram est nécessaire pour recevoir les messages Telegram. Il n’est pas nécessaire pour tester l’API web du chatbot.

### Scénarios de validation

1. Connecte-toi comme `client1` et dépose une demande Angular, par exemple `12000 DH` sur `24` mois. La demande reçoit une référence et le statut **En attente**.
2. Dans **Mes crédits**, génère un code temporaire. Dans Telegram, envoie `/link CODE`, puis `/credit`, le montant, la durée et `CONFIRMER`. La demande Telegram apparaît dans le même historique client.
3. Envoie `/credits` au bot pour consulter les demandes du compte Telegram lié et leurs statuts. Un chat non associé ne peut pas consulter les demandes d’un client.
4. Connecte-toi comme `advisor1`, ouvre **Conseiller**, vérifie les compteurs et le filtre de dates, puis accepte une demande. Pour tester le refus, saisis un motif avant de cliquer sur **Refuser**.
5. Reconnecte-toi comme `client1`, actualise **Mes crédits** et vérifie le statut final et la notification issue de Kafka.
6. En Telegram, commence une autre demande avec `/credit`, puis envoie `/cancel` avant `CONFIRMER`. Aucune nouvelle demande ne doit apparaître.
7. Connecte-toi comme `client2` et vérifie qu’il ne voit que ses demandes. Le rôle `CLIENT` ne peut pas ouvrir l’espace conseiller ni appeler ses routes de décision.
8. Pour vérifier la reprise des notifications, arrête `notification-service`, traite une demande, redémarre le consommateur et vérifie la notification côté client. Le traitement d’un même `eventId` ne doit pas créer de doublon.

### Captures du parcours de crédit

- [Demandes encore en attente dans l’espace conseiller](docs/screenshots/credit-demo-advisor-pending.png)
- [Demandes après les décisions du conseiller](docs/screenshots/credit-demo-advisor-final.png)
- [Historique client avec six notifications](docs/screenshots/credit-demo-client-history-notifications.png)
Avant de partager une capture, masque les codes Telegram encore valides et toute donnée personnelle inutile.
