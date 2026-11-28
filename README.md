# LexIA - PQR Service (`pqr-service`)

Microservice that manages **PQR requests** (Peticiones, Quejas, Reclamos, Sugerencias and Tutelas) for the **LexIA** AI legal platform. A citizen files a request, receives a unique filing number (*radicado*), and follows it through a controlled lifecycle until it is resolved with an official response.

## Stack and Standards

- Java 21, Spring Boot (WebMVC, Data JPA, Validation, Actuator)
- Port `8083` (`SERVER_PORT`), MySQL database `lexia_pqr_db` (**Database-per-Service**)
- `citizen_id` is a decoupled `VARCHAR(36)` with **no foreign key** to other services
- Flyway migrations (`V1__create_pqr_table.sql`, `V2__add_pqr_response.sql`) with `spring.jpa.hibernate.ddl-auto=validate`
- OpenAPI / Swagger UI: `http://localhost:8083/swagger-ui.html`
- Code, DTOs, validations and Swagger texts in English

## Package Structure (`com.lexia.pqr`)

```
config/        OpenApiConfig, RequestTraceFilter (traceId), GatewayTokenFilter (optional)
controller/    PqrController (/api/v1/pqrs)
dto/           CreatePqrRequest, UpdatePqrStatusRequest, PqrResponse
exception/     GlobalExceptionHandler, ErrorResponse, ResourceNotFoundException, InvalidPqrStateException
model/         Pqr (entity), PqrType, PqrStatus (lifecycle rules)
repository/    PqrRepository
service/       PqrService + impl/PqrServiceImpl
```

## REST API (`/api/v1/pqrs`)

| Method | Endpoint | Description | Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/pqrs` | File a PQR, generates `PQR-YYYY-NNNN`, status `SUBMITTED` | 201 / 400 |
| `GET` | `/api/v1/pqrs` | List all PQRs | 200 |
| `GET` | `/api/v1/pqrs/radicado/{radicado}` | Find by filing number | 200 / 404 |
| `GET` | `/api/v1/pqrs/citizen/{citizenId}` | Citizen history | 200 |
| `PATCH` | `/api/v1/pqrs/{id}/status` | Change status (response required to resolve) | 200 / 400 / 404 |

Example `POST` body:

```json
{
  "citizenId": "usr-8f3a-4b92-81e2-9f3b5c6d7e8f",
  "type": "PETITION",
  "title": "Child support legal advisory request",
  "description": "I request guidance regarding child support custody proceedings.",
  "category": "FAMILY"
}
```

Example `PATCH` body (to resolve):

```json
{ "status": "RESOLVED", "response": "Your advisory has been scheduled." }
```

## Status Lifecycle

| From | Allowed targets |
| :--- | :--- |
| `SUBMITTED` | `UNDER_REVIEW`, `CLOSED` |
| `UNDER_REVIEW` | `IN_PROGRESS`, `CLOSED` |
| `IN_PROGRESS` | `RESOLVED`, `CLOSED` |
| `RESOLVED` | `CLOSED`, `IN_PROGRESS` (reopen) |
| `CLOSED` | none (terminal) |

Invalid transitions, or resolving without a response, return `400`.

## Error Format

All errors use `ErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`, and `validationErrors` for field-level problems): `400` validation or malformed JSON or invalid transition, `404` not found, `500` generic message (stack traces only in logs).

## Configuration

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `SERVER_PORT` | `8083` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (SQL logs) or `prod` (quiet logs, Swagger off) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local MySQL | Database connection |
| `GATEWAY_TOKEN` | empty (disabled) | When set, `/api/**` requires header `X-Gateway-Token` |

Copy `.env.example` to `.env` for local overrides (`.env` is git-ignored).

## Observability

- `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- Every request has a `traceId` (reuses `X-Request-Id` from the gateway or generates one), shown in every log line and returned in the `X-Request-Id` response header.

## Run

```powershell
.\mvnw.cmd spring-boot:run          # local (needs MySQL on localhost:3306)
docker compose up --build           # service + MySQL (MySQL on host port 3308)
```

## Tests and CI

- `.\mvnw.cmd test` runs unit tests (service, status rules, controller with MockMvc, filters) and `PqrRepositoryIntegrationTest`, which runs Flyway V1 and V2 and the repository against a real MySQL test schema (`lexia_pqr_test_db`; override with `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`).
- `.github/workflows/ci.yml` builds and tests on every push and pull request, starting its own MySQL service.

## Future Work

JWT/OAuth2 validation (owned by the auth service and gateway), AI-assisted classification of requests, and asynchronous notifications when a PQR changes status.
