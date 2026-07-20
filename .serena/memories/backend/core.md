# Backend (com.graphapp) — Core

Spring Boot 3.2.1 / Java 17 / Maven. Primary app at repo root.

## Layers (under `src/main/java/com/graphapp/`)
`controller / service / repository / model / dto / util / config`. Graph algorithms via **JGraphT 1.5.2**; `util/JGraphTConverter` and `util/GraphGenerator` bridge domain models.

## Controllers (9, verified)
`GraphController`, `AlgorithmController`, `ExportController`, `UserController`, `UserProfileController`, `AdminDashboardController`, `ContributionController`, `AuthController`, `PublicController`.

## Tests (5, in `src/test/java/com/graphapp/`)
`AlgorithmServiceImplTest`, `AlgorithmContributionServiceImplTest`, `AlgorithmExecutionDispatcherTest`, `GraphGeneratorTest`, `GraphappApplicationTests` (Spring context-load smoke test — needs reachable DB to pass).

## Runtime config (`src/main/resources/application.properties`, verified)
- `spring.jpa.hibernate.ddl-auto=update` — schema auto-generated from `@Entity`; NO Flyway/Liquibase. Don't add manual DDL.
- MySQL URL has `createDatabaseIfNotExist=true`; DB auto-created. Creds via env `DB_USERNAME`/`DB_PASSWORD` (default `graphuser`/`graphpass`).
- JWT: `app.jwt.secret` (env `JWT_SECRET`), `app.jwt.expiration-ms=86400000`. `jjwt` 0.12.5.
- Bounds: `app.algorithm.max-vertices=10000`, `max-edges=50000`, `timeout-seconds=60`.
- Sandbox: `app.sandbox.timeout-seconds=30`, `app.sandbox.memory-limit=256m` (`service/execution/CodeExecutionService.java`).

## Code-execution sandbox
User-submitted algorithm code runs in isolated per-language Docker containers (`graph-sandbox-java/python/cpp`), spawned via mounted Docker socket. Defined under `profiles: ["sandbox"]` in `docker-compose.yml`. Build once with `docker compose --profile sandbox build` before running user code.

## API
Base path `/api`. Swagger UI `/swagger-ui.html`, OpenAPI `/api-docs` (Docker healthcheck hits `/api-docs`).
