# memories-backend

Spring Boot 4.1 / Java 21 REST API for an Memories Android client.

Packages are feature-based: `com.example.memories_backend.feature.<feature>.<layer>`.
Cross-cutting code lives in `common/`.

Run it (needs a `.env` next to `compose.yml` with `DB_USER` and `DB_PASSWORD`):

```bash
./mvnw package -DskipTests
docker compose up --build
```

Test it with `./mvnw test`; tests run on H2 and need no Docker.

Storage is PostgreSQL, configured only through the `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`
environment variables, which `compose.yml` fills from `.env`. H2 is test-only, in
`src/test/resources`. There are no profiles.

The schema is owned by Flyway migrations in `src/main/resources/db/migration`; Hibernate only
validates it. Every schema change is a new `V<n>__<what>.sql` in the same commit as the entity
change. Never edit a migration that has already run. Flyway is off in tests; H2 builds the schema
from the entities.

## Code documentation

Keep docs short. Verbose docs make the codebase slower to read, not clearer.

- **Class and method javadoc: 2 lines maximum.** Say what it does. Nothing else.
- **Say what it returns**, when the signature does not already make it obvious.
- **List status codes bare**: `200; 409 taken; 400 invalid`. Never explain what a status code
  means or why it was chosen.
- **No field docs** on records, entities or classes. Document a field only when the name genuinely
  is not enough.
- **No rationale, no alternatives, no history, no tradeoffs** in docs.
- Do not restate the method name in prose. `/** Registers a user. */` above `register` is noise.
- When a line is load-bearing in a way the next reader would casually undo, leave a **single-line**
  `//` comment on that line. One line, not a paragraph, and only where a real bug follows from
  removing it.

Good:

```java
/** Claims the caller's unique handle, once. 200; 409 taken or already set; 400 invalid. */
@PatchMapping("/me/username")
```

Too much:

```java
/**
 * Claims the caller's public handle - the only thing another person can type to
 * address them, since displayName is not unique, the id is a UUID and the email
 * is private.
 *
 * <p>Authenticated, but deliberately NOT gated on SOCIAL: a user with no handle
 * must obviously be able to reach this. Falls under anyRequest().authenticated()
 * in SecurityConfig, so it needs no matcher of its own.
 *
 * <p>200 on success; 409 if taken, reserved or already set; 400 if malformed.
 */
```

## API

Auth is stateless HTTP Basic; the login identifier is the **email**, not the username.
There is no session and no token, so every request carries the credentials.

Endpoints and their status codes are listed in README.md.

Interactive docs are at `/swagger-ui.html`, the raw OpenAPI document at `/v3/api-docs`. Both are
public and both are switched off with the `springdoc.*.enabled` properties.

Ids of synced entities (tags and memories) are client-generated UUIDs, so a retried create is safe.
Updates carry the `version` the client last received; a stale one is 409.

Every error response is an `ApiError`. `UserResponse.username` is reserved and always null; nothing
sets it.

## Rules

- Never return `User` or `AppUserDetails` from a controller — both expose the password hash. Use
  `UserResponse`.
- Never put `role` in a response.
- When an endpoint is added or changed, update the table in README.md in the same commit.
- Don't write `this.field` when nothing shadows it. Use `this.` only where a parameter or local
  has the same name, as in a constructor:

  ```java
  public class Example {
      private int number;

      Example(int number) {
          this.number = number; // needed: the parameter shadows the field
      }

      int doubled() {
          return number * 2; // not this.number
      }
  }
  ```

## Git commit rules

- **Always ask before committing.** Show what is staged and the proposed message, then wait for a
  yes. This covers `--amend` too.
- **Conventional Commits, subject line only.** No body, no `Co-Authored-By` trailer.
- Keep the subject to the change that matters. Do not catalogue everything in the diff.
- **Before every staging, check that this file still matches the codebase**, and update it in the
  same commit if it does not.
