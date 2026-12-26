# Architecture E-Bank

```mermaid
flowchart TD
    subgraph Identity
        AngularClient[Angular client]
        AngularAdvisor[Angular advisor]
        Keycloak[Keycloak OIDC realm ebank]
        AngularClient -. login and CLIENT role .-> Keycloak
        AngularAdvisor -. login and ADVISOR role .-> Keycloak
    end

    subgraph Applications
        Gateway[Gateway :9999]
        Customers[customer-service :8056]
        Accounts[ebank-service :8057]
        Bot[ebank-bot :8058]
        Credits[credit-service :8059]
        Notifications[notification-service :8060]
    end

    AngularClient -->|Bearer access token| Gateway
    AngularAdvisor -->|Bearer access token| Gateway
    Gateway --> Customers
    Gateway --> Accounts
    Gateway --> Credits
    Gateway --> Notifications
    Bot -->|MCP streamable HTTP; X-MCP-Token| Credits
    Bot -->|MCP streamable HTTP; X-MCP-Token| Customers
    Bot -->|MCP streamable HTTP; X-MCP-Token| Accounts

    Credits --> CreditH2[(H2 credit database)]
    Credits -->|publish after transaction commit; key = reference| Kafka[(Kafka credit-events)]
    Kafka -->|consumer group notification-service| Notifications
    Notifications --> NotificationH2[(H2 notification database)]
```

## Credit lifecycle

1. Angular sends an authenticated request, or Telegram calls the MCP tool after explicit confirmation.
2. `credit-service` resolves the Keycloak subject from the access token or the Telegram account link, validates the values, saves the request as `PENDING`, then publishes a uniquely identified `CREATED` event after the database transaction commits.
3. `ADVISOR` users list requests, filter by deposit dates, review counts and average processing time, and accept or reject a pending request. A rejection requires a reason.
4. The service saves the decision and publishes a `DECIDED` event after commit.
5. `notification-service` consumes the event, creates a client notification for a decision, and uses `eventId` as the notification primary key so redelivery cannot create a second row.
6. The client reads only notifications whose stored Keycloak subject matches their own subject.

## Telegram account binding

The authenticated client requests a six-digit, ten-minute, single-use code from `credit-service`. In Telegram, the client sends `/link CODE`; the bot forwards the code and Telegram chat ID through MCP. Future credit submissions are resolved from that stored chat-to-subject link. An unfinished conversation is held in bot memory and does not create a request; the MCP submission tool is called only after the user confirms the recap.

The `/credits` command uses MCP to list requests for the Keycloak subject bound to the Telegram chat. It never accepts a client subject from the caller, and an unlinked chat is denied.

