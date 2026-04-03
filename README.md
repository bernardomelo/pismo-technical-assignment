# Credit API

A REST API for managing accounts and transactions, built as a technical assessment for Pismo.

## Tech Stack

- Java 21
- Spring Boot 3.2.5
- Spring Data JPA
- PostgreSQL 16
- Flyway
- Maven
- Lombok
- SpringDoc OpenAPI (Swagger UI)

---

## Prerequisites

| Tool | Version |
|------|---------|
| Docker | 24+ (with Compose v2) |
| Java | 21 |
| Maven | 3.9+ |

Java and Maven are only required for running the app locally or running tests. For Docker-only usage, Docker is sufficient.

---

## Environment setup

Before running the application with Docker, create a `.env` file in the project root. Docker Compose reads it automatically to populate the variables referenced in `docker-compose.yml`.

```bash
# .env
DB_NAME=pismo
DB_USERNAME=postgres
DB_PASSWORD=your_password_here
API_KEY=your_api_key_here
SWAGGER_ENABLED=true
```

| Variable | Description |
|----------|-------------|
| `DB_NAME` | PostgreSQL database name |
| `DB_USERNAME` | PostgreSQL user |
| `DB_PASSWORD` | PostgreSQL password |
| `API_KEY` | Secret key required in the `X-API-Key` header for all endpoints except `/actuator/health` |
| `SWAGGER_ENABLED` | Set to `true` to expose Swagger UI and `/api-docs`, `false` to disable |

> **Note:** Never commit the `.env` file. It is already listed in `.gitignore`.

---

## Running with Docker (recommended)

The simplest way to run the full application:

```bash
docker compose up
```

This starts two containers: the PostgreSQL database and the Spring Boot application. Flyway runs the migrations automatically on startup. The API is available at `http://localhost:8080`.

If you set `SWAGGER_ENABLED=true` in your `.env`, Swagger UI is available at `http://localhost:8080/swagger-ui.html`.


---

## Running locally

**1. Start only the database:**

```bash
docker compose up db
```

**2. Run the application:**

```bash
mvn spring-boot:run
```

The application connects to `localhost:5432/pismo` using the credentials in `application.properties`. Flyway runs migrations on startup.

**Swagger UI** is available at `http://localhost:8080/swagger-ui.html` (no API key required to access the UI).

---

## Running tests

Tests use an H2 in-memory database via the `test` Spring profile — no Docker or external dependencies required.

```bash
mvn test
```

The test suite is organized in three layers:

| Layer | Pattern | What it tests |
|-------|---------|---------------|
| Unit | `*Test.java` | Service logic in isolation with Mockito — no Spring context |
| Integration | `*IT.java` | Repository queries and service+DB interactions via H2 |
| E2E | `*E2ETest.java` | Full HTTP request/response cycle with `TestRestTemplate` |

All three layers run on every `mvn test` invocation. To run a single class:

```bash
mvn test -Dtest=TransactionServiceTest
```

---

## Project structure

```
src/main/java/com/pismo/credit/
├── controller/       # REST layer 
├── service/          # Business logic 
├── repository/       # Spring Data JPA interfaces
├── entity/           # JPA entities: Account, Transaction, OperationType
├── dto/              # Request/response objects
├── exception/        # Domain exceptions + GlobalExceptionHandler
├── filter/           # ApiKeyFilter (auth)
└── config/           # SwaggerConfig
src/main/resources/
└── db/migration/     # Flyway scripts: V1 accounts, V2 operation_types, V3 transactions
```

---

## Authentication

All endpoints except `/actuator/health` require the `X-API-Key` header:

```
X-API-Key: your_api_key_here
```

Requests without a valid key return `401 Unauthorized`. Swagger UI and `/api-docs` paths are exempt from auth when `SWAGGER_ENABLED=true`.

---

## API Reference

### Create an account

```
POST /accounts
```

**Request body:**
```json
{
  "document_number": "12345678900"
}
```

**Response `201 Created`:**
```json
{
  "account_id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "document_number": "12345678900"
}
```

---

### Get an account

```
GET /accounts/{id}
```

**Response `200 OK`:**
```json
{
  "account_id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "document_number": "12345678900"
}
```

---

### Process a transaction

```
POST /transactions
```

**Request body:**
```json
{
  "account_id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "operation_type_id": 1,
  "amount": 50.00
}
```

**Response `201 Created`:**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "account_id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "operation_type_id": 1,
  "amount": -50.00,
  "event_date": "2026-04-02T10:00:00"
}
```

Debit transactions (`operation_type_id` 1–3) are stored with a **negative** amount. Payment transactions (`operation_type_id` 4) are stored with a **positive** amount.

**Operation types:**

| ID | Description | Type |
|----|-------------|------|
| 1 | COMPRA A VISTA | Debit |
| 2 | COMPRA PARCELADA | Debit |
| 3 | SAQUE | Debit |
| 4 | PAGAMENTO | Payment |

---

### List transactions

```
GET /transactions
```

Returns a paginated list of all transactions. Accepts an optional `accountId` query parameter to filter by account.

**Query parameters:**

| Parameter | Required | Default | Description |
|-----------|----------|---------|-------------|
| `accountId` | No | — | Filter by account UUID |
| `page` | No | 0 | Page number (zero-based) |
| `size` | No | 20 | Page size |
| `sort` | No | `event_date,desc` | Sort field and direction |

**Example:**
```
GET /transactions?accountId=f47ac10b-58cc-4372-a567-0e02b2c3d479&page=0&size=10
```

**Response `200 OK`:**
```json
{
  "content": [
    {
      "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
      "account_id": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
      "operation_type_id": 1,
      "amount": -50.00,
      "event_date": "2026-04-02T10:00:00"
    }
  ],
  "total_elements": 1,
  "total_pages": 1,
  "size": 10,
  "number": 0
}
```

---

### Health check

```
GET /actuator/health
```

No authentication required.

```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" }
  }
}
```

---

## Error responses

All errors follow a consistent format:

```json
{
  "timestamp": "2026-04-02T10:00:00",
  "status": 404,
  "error": "Account not found"
}
```

| Status | Meaning |
|--------|---------|
| `400` | Invalid request body or failed validation |
| `401` | Missing or invalid API key |
| `404` | Resource not found |
| `409` | Duplicate document number |
| `500` | Unexpected server error |
