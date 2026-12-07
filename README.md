# sumpositive-backend

Spring Boot (Java 17, Maven) modular backend.

## Modules
`platform`, `organization`, `user`, `accesscontrol`, `project`, `ticket`, `itsupport`, `audit`, `dashboard`
plus shared `config`, `security` and `common`.

Each module follows: `controller / service / repository / entity / dto (request, response) / mapper`.
The `specification` folders hold JPA `Specification` classes for dynamic filtering (used with `JpaSpecificationExecutor`).

## Configuration (environment variables)
Copy `.env.example` to `.env` and edit it. Docker Compose reads `.env` automatically.

| Variable | Purpose | Default |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` | `dev` |
| `SERVER_PORT` | HTTP port | `8080` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection | dev defaults only |
| `JWT_SECRET` | HMAC signing key, 32+ chars | dev default only, required in prod |
| `JWT_EXPIRATION_MS` / `JWT_REFRESH_EXPIRATION_MS` | token lifetimes | 15 min / 7 days |
| `SWAGGER_ENABLED` | expose Swagger in prod | `false` |

## Run locally
```bash
docker compose up -d db      # needs DB_PASSWORD set in .env
mvn spring-boot:run          # dev profile, uses defaults if no env vars are set
```
Swagger UI: http://localhost:8080/swagger-ui.html

## Notes
- Folders without code contain a `.gitkeep` so Git keeps them. Delete it once a folder has real files.
- Database migrations go in `src/main/resources/db/migration` (Flyway).
