# memories-backend

REST API for the Memories Android app, built with Spring Boot 4.1, Java 21 and PostgreSQL.

## Run

Create a `.env` file next to `compose.yml`:

```
DB_USER=memories
DB_PASSWORD=change-me
```

Then build and start the app and the database:

```bash
./mvnw package -DskipTests
docker compose up --build
```

## Test

```bash
./mvnw test
```

Tests run against an in-memory H2 database, so Docker is not needed.

## API

The API currently uses HTTP Basic auth, with the account's email and password.

| Endpoint | Auth | Returns |
|---|---|---|
| `POST /api/register` | public | 201 created; 409 email taken; 400 invalid |
| `POST /api/login` | basic | 200 the user; 401 unauthenticated |
| `POST /api/logout` | public | 204 |
| `GET /api/me` | basic | 200 the user; 401 unauthenticated |
| `GET /api/tags` | basic | 200 the caller's tags |
| `POST /api/tags` | basic | 201 created; 200 already created; 409 name or id taken; 400 invalid |
| `PUT /api/tags/{id}` | basic | 200 updated; 404 not found; 409 stale version or name taken; 400 invalid |
| `DELETE /api/tags/{id}` | basic | 204 |
| `POST /api/tags/delete` | basic | 204; 400 invalid |
| `GET /api/memories?filter=ALL\|FAVOURITE&sortBy=DATE_ADDED\|MEMORY_DATE\|TITLE&order=ASC\|DESC&date=2026-12-15` | basic | 200 the caller's non-hidden memories (defaults ALL, DATE_ADDED, DESC; `date` optional, keeps only memories of that date); 400 unknown value or bad date |
| `GET /api/memories/hidden` (same query parameters) | basic | 200 the caller's hidden memories; 400 unknown value |
| `GET /api/memories/on-this-day?date=2026-12-15` | basic | 200 the caller's non-hidden memories from 1, 2, 3 weeks, 1, 2, 3, 6 months and every year before `date`, newest first; 400 missing or bad date |
| `GET /api/memories/{id}` | basic | 200 the memory; 404 not found |
| `POST /api/memories` | basic | 201 created; 200 already created; 409 id taken; 400 invalid or bad tag id |
| `PUT /api/memories/{id}` | basic | 200 updated; 404 not found; 409 stale version; 400 invalid or bad tag id |
| `DELETE /api/memories/{id}` | basic | 204 |
| `POST /api/memories/delete` | basic | 204; 400 invalid |

Every error response has the same shape:

```json
{"status": 409, "error": "Conflict", "message": "A tag with this name already exists", "fieldErrors": {}}
```

Interactive docs are at `/swagger-ui.html` and the OpenAPI document at `/v3/api-docs`.
