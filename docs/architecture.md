# Architecture E-Bank

```mermaid
flowchart LR
    Client[Client] --> Angular[Interface Angular]
    Advisor[Conseiller] --> Angular
    Angular <-->|Connexion OIDC et rôles CLIENT / ADVISOR| Keycloak[Keycloak :8180<br/>realm ebank]

    Angular -->|Parcours 1 : demande, liaison et décision<br/>JWT Bearer| Gateway[Gateway :9999]
    Gateway --> Credit[credit-service :8059]
    Gateway --> Accounts[ebank-service :8057]
    Gateway --> Customers[customer-service :8056]
    Gateway --> Notifications[notification-service :8060]
    Gateway -.-> Eureka[Eureka :8761]
    Credit -.-> Eureka
    Accounts -.-> Eureka
    Customers -.-> Eureka
    Notifications -.-> Eureka

    TelegramClient[Client Telegram] --> TelegramBot[ebank-bot :8058]
    TelegramBot -.-> Eureka
    TelegramBot -->|Parcours 2 : /link, /credit, /credits<br/>MCP streamable HTTP + jeton de service| Credit
    TelegramBot -->|Questions clients<br/>MCP streamable HTTP| Customers
    TelegramBot -->|Questions comptes<br/>MCP streamable HTTP| Accounts

    Credit --> CreditDB[(H2 crédits)]
    Credit -->|CREATED / DECIDED<br/>clé = référence de demande| Kafka[(Kafka :9092<br/>topic credit-events)]
    Kafka -->|consumer group notification-service| Notifications
    Notifications --> NotificationDB[(H2 notifications)]
    Angular -->|Lecture des notifications avec JWT| Gateway
```

## Les deux parcours de dépôt

1. **Depuis Angular** : le client s’authentifie auprès de Keycloak dans le realm `ebank`. Angular envoie son JWT à la Gateway, qui route la demande vers `credit-service`. Le conseiller suit le même parcours avec le rôle `ADVISOR` pour accepter ou refuser une demande ; un motif est obligatoire en cas de refus.
2. **Depuis Telegram** : le client connecté à Angular génère un code à six chiffres, à usage unique et valable dix minutes. Il envoie `/link CODE` au bot. Une fois le chat associé au sujet Keycloak du client, `/credit` collecte le montant et la durée, puis appelle l’outil MCP de `credit-service` seulement après `CONFIRMER`. `/credits` consulte les demandes liées au chat. Le bot ne reçoit pas le JWT du navigateur : le lien Telegram sert à retrouver le sujet client côté service.

## Keycloak

Docker Compose démarre Keycloak en mode de développement et importe `infra/keycloak/import/ebank-realm.json`. Le realm expose les rôles `CLIENT` et `ADVISOR`. Angular utilise OIDC et transmet les JWT aux API protégées ; les services valident leur issuer et les rôles avant d’autoriser les opérations. Le compte conseiller ne peut pas utiliser les opérations réservées au client, et un client ne peut pas traiter les décisions.

## Appels MCP

`ebank-bot` est client MCP des serveurs exposés par `customer-service`, `ebank-service` et `credit-service` via HTTP streamable. Ces appels servent aux questions sur les clients et comptes, à la liaison Telegram et au parcours de crédit. Les appels internes MCP utilisent le jeton de service configuré par `CREDIT_MCP_SHARED_SECRET`; le token BotFather est uniquement la clé d’accès à Telegram. Les commandes Telegram de crédit utilisent l’identifiant du chat associé, jamais un identifiant client fourni dans le message.

## Kafka et notifications

Après validation de la transaction de création ou de décision, `credit-service` publie un événement `CREATED` ou `DECIDED` dans le topic `credit-events`. La référence de la demande sert de clé de message. `notification-service`, dans le groupe consommateur du même nom, lit ces événements et persiste les notifications de décision. `eventId` sert de clé de notification afin qu’une nouvelle livraison ne crée pas de doublon. Angular récupère les notifications autorisées pour le sujet Keycloak courant.

## Configuration locale

- Eureka écoute sur `localhost:8761` et permet à la Gateway de découvrir les services enregistrés.
- Kafka fonctionne en mode KRaft sur `localhost:9092`, avec trois partitions et un volume Docker persistant. Le topic est `credit-events` et le groupe consommateur est `notification-service`.
- Keycloak est publié sur `localhost:8180`; les API utilisent l’issuer `http://localhost:8180/realms/ebank`.
- Les valeurs de développement pour `CREDIT_MCP_SHARED_SECRET` ne doivent pas être réutilisées dans un déploiement réel. `GROQ_API_KEY` et `TELEGRAM_TOKEN` sont fournis dans l’environnement du terminal de lancement et ne sont pas enregistrés dans Git.
