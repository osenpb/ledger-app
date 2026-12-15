<h1 align="center">Ledger</h1>

<p align="center">
  A double-entry ledger that business systems post to, and that can prove its numbers.<br />
  Idempotent postings, an append-only journal, reconciliation and period close.<br />
  Java 21 + Spring Boot (WebFlux, R2DBC, Kafka) on the backend, React + TypeScript on the front end.
</p>

> **Status: demo project.** The API has no authentication, and it has not been tried against a real business system or a real bank statement.

## Preview

<p align="center">
  <img src="docs/screenshots/movements.png" alt="Live list of journal entries" width="900" />
</p>

| Accounts and balances | Trial balance |
| --- | --- |
| ![Accounts with their balances](docs/screenshots/accounts.png) | ![Trial balance by account](docs/screenshots/trial-balance.png) |

| Reconciliation | Failed messages |
| --- | --- |
| ![Differences between a source system and the ledger](docs/screenshots/reconciliation.png) | ![Events that could not be posted](docs/screenshots/dead-letters.png) |

<sub>Screenshots taken with invented data. The interface is in Spanish.</sub>

## What it does

- **Posts from any system** through REST or Kafka. A new system needs accounts and posting rules, not code.
- **Posts each operation once**, however many times it is sent.
- **Corrects by reversal**: entries are never edited or deleted.
- **Reconciles** the ledger against a source system or a bank statement (CSV, with a format per account) and tracks every difference until it is resolved.
- **Closes periods** and produces the trial balance at any date.
- **Keeps failed events** in a dead letter list where they can be reprocessed or discarded.
- **Shows new entries live** in the web app.

## Guarantees

| Rule | How it is enforced |
|---|---|
| Debits equal credits per currency in every entry | Domain (`Posting`) and a deferred trigger in the database |
| The journal only grows | A trigger rejects `UPDATE` and `DELETE` |
| The same request is posted once | `UNIQUE (source_system, external_id)` |
| No overdraft on accounts that do not allow it | Account locking and `CHECK` |
| No deadlocks between crossed entries | Accounts are locked in id order |
| An entry is reversed only once | Lock on the original and `UNIQUE (reverses_entry_id)` |
| No entry without its event | Outbox row written in the same transaction as the entry |

## Architecture

Diagrams follow the [C4 model](https://c4model.com), levels 1 and 2. Levels 3 and 4 (components and code) are left out on purpose: they would only repeat the package structure of each service. The editable sources are the SVG files in `docs/architecture/`.

### Level 1 - System context

![C4 level 1: an accountant uses the ledger platform, which receives commission events](docs/architecture/c4-context.png)

### Level 2 - Containers

![C4 level 2: containers of the ledger platform, with services, Kafka topics and databases](docs/architecture/c4-containers.png)

Dashed arrows are calls or events. An arrow into the Kafka box means the service publishes; an arrow out of it means the service consumes. The three databases are separate schemas in one PostgreSQL container.

The same flow, including the dead letter topic:

```mermaid
flowchart LR
  web[React app] -->|REST + SSE| ledger[ledger-service]
  web -->|REST| recon[reconciliation-service]
  web -->|REST| report[reporting-service]
  system[Business system] -->|REST| ledger
  system -->|events| kafka[(Kafka)]
  kafka --> ledger
  kafka -.->|failed events| dlt[(Dead letter topic)]
  dlt --> ledger
  ledger -->|R2DBC| ledgerdb[(ledger_db)]
  ledger -->|EntryPosted, AccountCreated| kafka
  kafka -->|ledger.entries.v1, ledger.accounts.v1| recon
  kafka -->|ledger.entries.v1, ledger.accounts.v1| report
  recon -->|R2DBC| recondb[(reconciliation_db)]
  report -->|R2DBC| reportdb[(reporting_db)]
```

## Run it

Requires Java 21, Node 24 and Docker.

```bash
docker compose up -d                  # PostgreSQL on port 5437, Kafka on 29092

cd ledger-service
LEDGER_MESSAGING_ENABLED=true ./mvnw spring-boot:run   # API on http://localhost:8084

cd ../reconciliation-service          # in another terminal
./mvnw spring-boot:run                # API on http://localhost:8085

cd ../reporting-service               # in another terminal
./mvnw spring-boot:run                # API on http://localhost:8086

cd ../frontend                        # in another terminal
npm ci
npm run dev                           # web app on http://localhost:5173
```

Without `LEDGER_MESSAGING_ENABLED=true` the ledger works, but reconciliation receives no entries.

If the PostgreSQL volume already existed, create the other two databases once:

```bash
docker compose exec postgres psql -U postgres -f /docker-entrypoint-initdb.d/01-reconciliation.sql
docker compose exec postgres psql -U postgres -f /docker-entrypoint-initdb.d/02-reporting.sql
```

To run the three services in containers instead (the front end still runs with `npm run dev`):

```bash
docker compose --profile app up -d --build
```

The web app has an optional login (`VITE_AUTH_ENABLED=true`) that expects a separate identity service on port 8080. It is off by default.

## Tests

```bash
cd ledger-service        # or reconciliation-service, or reporting-service
./mvnw verify            # unit and integration tests, format check and SpotBugs (needs Docker)
./mvnw spotless:apply    # formats the code
```

The integration tests start their own PostgreSQL and Kafka with Testcontainers.

## Connect a business system

1. **Accounts:** `POST /api/accounts`. The chart of accounts is explicit; the ledger does not invent accounts.
2. **Rules:** `PUT /api/posting-rules` with `{sourceSystem, eventType, debitAccount, creditAccount}`. Accounts are codes and may contain `{currency}` or an event attribute, as in `payable:participant:{participantId}:{currency}`.
3. **Events:** `POST /api/events`, or the `ledger.events.v1` Kafka topic.

```json
{"sourceSystem":"pos","eventId":"op-123","eventType":"PaymentReceived",
 "occurredAt":"2026-12-10T12:00:00Z","amount":"50.00","currency":"PEN",
 "description":"Sale","attributes":{"participantId":"ana"}}
```

`eventId` must be the id of the operation in the source system, not the id of the transport message. A resend then returns 200 without posting again, the same id with other content returns 409, and reconciliation can match each entry to its source record. A negative amount swaps the sides. An event with no rule or an unknown account returns 422; from Kafka it goes to the dead letter topic without retries.

The ledger also has a dedicated consumer for a commissions engine (`commissions.events.v1`): accrued, reversed and paid commissions are posted with fixed rules. Failures are retried with backoff and end up in the dead letter topic.

## Published events

With messaging enabled, every new entry (reversals included) is published to `ledger.entries.v1` as `EntryPosted`; see the [example](contracts/entry-posted.json). New accounts go to `ledger.accounts.v1` as `AccountCreated` ([example](contracts/account-created.json)). Delivery is at least once, so consumers must ignore an `entryId` they have already seen. Reconciliation and reporting each keep their own copy of both topics. With messaging disabled, entries wait in the outbox and are sent when it is turned on.

## API

The reconciliation and bank routes are served by `reconciliation-service` (port 8085) and the report routes by `reporting-service` (port 8086), each from its own copy of the ledger; `GET /api/reconciliations/status` and `GET /api/reports/status` tell how recent that copy is. The rest is served by the ledger (port 8084).

| Method | Path | Notes |
|---|---|---|
| GET, POST | `/api/accounts` | types: ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE |
| GET | `/api/accounts/{id}`, `/api/accounts/{id}/lines` | balance and paged statement |
| POST | `/api/entries` | 201 new, 200 repeated, 409 conflict, 422 broken rule |
| GET | `/api/entries`, `/api/entries/{id}`, `/api/entries/lookup` | feed, detail and search by source id |
| GET | `/api/entries/stream` | new entries as server-sent events |
| POST | `/api/entries/{id}/reversals` | inverse entry |
| POST | `/api/events` | business event, posted by its rule |
| GET, PUT, DELETE | `/api/posting-rules` | posting rules |
| GET, POST | `/api/reconciliations` | run history, new run against a source system |
| PATCH | `/api/reconciliations/items/{id}` | resolve, ignore or reopen a difference |
| POST | `/api/bank-reconciliations` | run against a CSV bank statement ([sample](reconciliation-service/samples/extracto-ejemplo.csv)) |
| GET, PUT, DELETE | `/api/bank-formats/{accountCode}` | CSV format of a bank account |
| GET | `/api/reports/balance-sheet` | assets, liabilities and equity per currency up to `asOf`; `balanced` says whether they add up |
| GET | `/api/reports/income-statement` | revenue, expenses and net income per currency for `from` (inclusive) to `to` (exclusive) |
| GET | `/api/trial-balance` | debits and credits by account at a date |
| GET, POST | `/api/periods`, `/api/periods/close` | period close |
| GET | `/api/dead-letters` | failed events; `POST /{id}/reprocess` and `/{id}/discard` |
| GET | `/api/integrity` | checks stored balances against the sum of the lines |

Health is at `/actuator/health`, and the metric `ledger.dead_letters.pending` tells how many events are waiting.

## Under the hood

```
ledger-service/           accounts, entries, periods (Maven project)
reconciliation-service/   source and bank reconciliation (Maven project)
reporting-service/        balance sheet and income statement (Maven project)
contracts/                examples of the published messages
frontend/                 React app
docker-compose.yml        PostgreSQL and Kafka
```

Each service has a hexagonal layout: `domain` holds the rules and does not depend on Spring, `application` holds the use cases and their ports, `infrastructure` holds the controllers, messaging and R2DBC persistence. Flyway manages the schema. The front end uses TanStack Query and Tailwind CSS.

## Not done yet

- Authentication and authorization in the API.
- An end-to-end test with a real business system and a real bank statement.
- Alerts when an event reaches the dead letter topic.
- Held balances, currency conversion and migration of historical data.
