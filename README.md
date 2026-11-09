# CQRS & Event Sourcing Bank Account Management (Axon + Spring Boot)

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?logo=springboot&logoColor=white)
![Axon Framework](https://img.shields.io/badge/Axon%20Framework-4.10.3-1F6FEB)
![Maven](https://img.shields.io/badge/Maven-3.x-C71A36?logo=apachemaven&logoColor=white)

## Domain Context
This project implements a bank account management system where account state changes are business-sensitive and must be auditable. Instead of mutating a single account row for every operation, the system records each domain fact (account creation, activation, credit, debit, status change) as an immutable event. This makes it possible to reconstruct account state, inspect the full event history, and separate write-side validation from read-side querying.

## Problem and Design Choice
A traditional CRUD approach stores only the latest balance and status. That model loses operational history, makes audit/replay difficult, and couples business-rule validation with read-optimized persistence concerns.

This project applies **CQRS** and **Event Sourcing** with **Axon Framework**:

- **Command side (write model):** REST commands are dispatched through Axon `CommandGateway` to an `AccountAggregate`. The aggregate validates business rules and applies domain events.
- **Event store (source of truth):** Events are persisted in Axon Server's event store and replayed through `@EventSourcingHandler` methods to rebuild aggregate state.
- **Query side (read model):** `@EventHandler` projections consume events and maintain denormalized JPA entities (`Account`, `AccountOperation`) in PostgreSQL for fast queries.
- **Real-time updates:** Credit/debit projections emit updates through Axon `QueryUpdateEmitter`, and clients can subscribe via SSE (`/query/account/watch/{accountId}`).

## Architecture Overview

### Command Side (Write)
- `POST /commands/account/create` -> `AddAccountCommand`
- `PUT /commands/account/credit` -> `CreditAccountCommand`
- `PUT /commands/account/debit` -> `DebitAccountCommand`
- `PUT /commands/account/status` -> `UpdateAccountStatusCommand`
- `GET /commands/account/events/{accountId}` -> reads the aggregate event stream from Axon Server

The `AccountAggregate` enforces rules such as:
- initial balance must be greater than zero
- credit/debit amounts must be greater than zero
- account must be `ACTIVATED` before credit/debit
- debit cannot exceed current balance
- status update must change to a different status

### Query Side (Read)
- `GET /query/account/all` -> returns projected accounts
- `GET /query/account/statement/{accountId}` -> returns account + operations
- `GET /query/account/watch/{accountId}` (SSE) -> streams live `AccountOperation` updates on credit/debit

### Real-Time SSE Flow
1. Client opens an SSE subscription to `/query/account/watch/{accountId}`.
2. Command side emits `AccountCreditedEvent` or `AccountDebitedEvent`.
3. Projection stores the operation in PostgreSQL.
4. Projection emits the saved operation via `QueryUpdateEmitter`.
5. Subscription query pushes the operation to connected SSE clients.

## Project Structure

```text
cqrs-axon-spring-boot/
|-- docker-compose.yml
|-- pom.xml
|-- docs/
|   |-- class-diagram.mmd
|   `-- screenshots/
|       |-- axon-server.png
|       |-- pgadmin.png
|       |-- sse-watch.png
|       `-- swagger-ui.png
|-- src/
|   |-- main/
|   |   |-- java/io/github/hichambenhsine/cqrs/
|   |   |   |-- CqrsAxonApplication.java
|   |   |   |-- config/
|   |   |   |   `-- GlobalExceptionHandler.java
|   |   |   |-- enums/
|   |   |   |   |-- AccountStatus.java
|   |   |   |   `-- OperationType.java
|   |   |   |-- command/
|   |   |   |   |-- aggregates/AccountAggregate.java
|   |   |   |   |-- commands/
|   |   |   |   |   |-- AddAccountCommand.java
|   |   |   |   |   |-- CreditAccountCommand.java
|   |   |   |   |   |-- DebitAccountCommand.java
|   |   |   |   |   `-- UpdateAccountStatusCommand.java
|   |   |   |   |-- controllers/AccountCommandController.java
|   |   |   |   |-- dto/
|   |   |   |   |   |-- AddAccountRequestDTO.java
|   |   |   |   |   |-- CreditAccountRequestDTO.java
|   |   |   |   |   |-- DebitAccountRequestDTO.java
|   |   |   |   |   `-- UpdateAccountStatusRequestDTO.java
|   |   |   |   `-- events/
|   |   |   |       |-- AccountActivatedEvent.java
|   |   |   |       |-- AccountCreatedEvent.java
|   |   |   |       |-- AccountCreditedEvent.java
|   |   |   |       |-- AccountDebitedEvent.java
|   |   |   |       `-- AccountStatusUpdatedEvent.java
|   |   |   `-- query/
|   |   |       |-- controllers/AccountQueryController.java
|   |   |       |-- dto/AccountStatementResponseDTO.java
|   |   |       |-- entities/
|   |   |       |   |-- Account.java
|   |   |       |   `-- AccountOperation.java
|   |   |       |-- handlers/
|   |   |       |   |-- AccountEventHandler.java
|   |   |       |   `-- AccountQueryHandler.java
|   |   |       |-- queries/
|   |   |       |   |-- GetAccountStatementQuery.java
|   |   |       |   |-- GetAllAccountsQuery.java
|   |   |       |   `-- WatchEventQuery.java
|   |   |       `-- repositories/
|   |   |           |-- AccountOperationRepository.java
|   |   |           `-- AccountRepository.java
|   |   `-- resources/
|   |       |-- application.properties
|   |       `-- static/index.html
|   `-- test/
|       |-- java/io/github/hichambenhsine/cqrs/
|       |   |-- AxonTestConfig.java
|       |   |-- command/aggregates/AccountAggregateTest.java
|       |   `-- query/AccountIntegrationTest.java
|       `-- resources/application.properties
`-- README.md
```

## UML Diagram
- Mermaid class diagram: [`docs/class-diagram.mmd`](docs/class-diagram.mmd)

The diagram summarizes the command-side aggregate/events, query-side projections/entities, and the main controller/query-gateway interactions.

## Prerequisites
- Java 21
- Maven 3.9+ (or a compatible Maven 3.x)
- Docker + Docker Compose

## Run Infrastructure (Docker)
Start PostgreSQL, PgAdmin, and Axon Server:

```bash
docker compose up -d
```

Services:
- PostgreSQL: `localhost:5432` (`account_db`, user `postgres`, password `postgres`)
- PgAdmin: `http://localhost:8088` (login `admin@admin.com` / `admin`)
- Axon Server dashboard: `http://localhost:8024` (gRPC endpoint `localhost:8124`)

To stop infrastructure:

```bash
docker compose down
```

## Build and Test
Run the automated test suite (uses H2 and embedded Axon bus/event store; no Docker required):

```bash
mvn clean test
```

## Run the Application
After Docker services are running:

```bash
mvn spring-boot:run
```

Application URLs:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Live SSE monitor page: `http://localhost:8080/`
- Axon Server UI: `http://localhost:8024`
- PgAdmin: `http://localhost:8088`

## Manual API Walkthrough (for screenshots)
1. Open Swagger UI (`http://localhost:8080/swagger-ui.html`).
2. Create an account with `POST /commands/account/create`:
   ```json
   {
     "initialBalance": 1000,
     "currency": "MAD"
   }
   ```
   Copy the returned account ID.
3. Credit the account with `PUT /commands/account/credit`:
   ```json
   {
     "accountId": "<ACCOUNT_ID>",
     "amount": 200,
     "currency": "MAD"
   }
   ```
4. Debit the account with `PUT /commands/account/debit`:
   ```json
   {
     "accountId": "<ACCOUNT_ID>",
     "amount": 150,
     "currency": "MAD"
   }
   ```
5. Query read model:
   - `GET /query/account/all`
   - `GET /query/account/statement/{accountId}`
6. Inspect event store history:
   - `GET /commands/account/events/{accountId}`
7. Watch real-time updates (SSE):
   - Browser: `http://localhost:8080/?accountId=<ACCOUNT_ID>`
   - Or curl:
     ```bash
     curl -N http://localhost:8080/query/account/watch/<ACCOUNT_ID>
     ```
   Then trigger another credit/debit from Swagger UI and observe the live event.

## Screenshots
Place captured screenshots in `docs/screenshots/` and reference them below.

- Swagger UI (command/query endpoints): `docs/screenshots/swagger-ui.png`
- Axon Server dashboard / event store: `docs/screenshots/axon-server.png`
- PgAdmin (PostgreSQL read model): `docs/screenshots/pgadmin.png`
- SSE live monitor / curl stream: `docs/screenshots/sse-watch.png`

![Swagger UI](docs/screenshots/swagger-ui.png)
![Axon Server](docs/screenshots/axon-server.png)
![PgAdmin](docs/screenshots/pgadmin.png)
![SSE Watch](docs/screenshots/sse-watch.png)

## Notes
- The command side uses Axon Server as the event store and message routing infrastructure.
- The query side persists a denormalized projection in PostgreSQL for efficient reads.
- REST command validation errors are mapped to HTTP 400 responses for clear API feedback.
