# AGENTS.md

Compact guidance for agents working in this repo. Verify against code before acting; the README is partly stale (see below).

## Layout

Two separate builds, not a monorepo with a shared toolchain:
- **Backend** — Spring Boot 3.2 / Java 17 / Maven, at repo root (`pom.xml`, `src/`). This is the primary app.
- **Frontend** — Vite + React 18, in `frontend/` (own `package.json`). Served on port 3000, proxies `/api` → `localhost:8080`.

The root `package.json` is NOT the frontend build file and is effectively unused — ignore it; the real one is `frontend/package.json`. A Maven wrapper (`mvnw`/`mvnw.cmd`) exists, so `./mvnw` works without a system `mvn`.

## Backend commands

- Build/run: `mvn clean install` then `mvn spring-boot:run` (or `java -jar target/*.jar`).
- All tests: `mvn test`. Single test class: `mvn test -Dtest=<ClassName>`.
- Integration tests (if any): `mvn verify`.
- Full stack (recommended): `run.sh` (Linux) / `run.bat` (Windows) → `docker-compose up -d --build`. Requires Docker.
- **`run.sh` / `run.bat` do NOT build the code-execution sandbox images.** User-submitted algorithm code runs in isolated per-language Docker containers (`graph-sandbox-java/python/cpp`). Build them once first:
  - `docker compose --profile sandbox build` (images: `graph-sandbox-java:latest`, `graph-sandbox-python:latest`, `graph-sandbox-cpp:latest`).
  - Defined under `profiles: ["sandbox"]` in `docker-compose.yml`, built from `docker/sandbox/Dockerfile.*`. The backend spawns them via the **mounted Docker socket** (`/var/run/docker.sock`), so a host Docker daemon is required — they are not part of the normal `up` build.

Local (non-Docker) runs need a running MySQL 8.0 with DB `graph_db`, user `graphuser`/`graphpass` (defaults in `src/main/resources/application.properties`).

## Facts that are easy to get wrong

- **Entry point is `com.graphapp.GraphappApplication`**, not `GraphAlgorithmSystemApplication` as the README claims.
- **Lombok is in use** (`@Getter/@Setter/@Builder` etc. on entities/DTOs). Keep using Lombok rather than hand-writing getters/setters.
- **JPA `ddl-auto=update`** — schema is auto-generated/migrated from `@Entity` classes. There are no Flyway/Liquibase migrations; do not add manual DDL unless intentional. (`init-mysql.sql` is informational.)
- **The README is stale and partly in Vietnamese** — it claims the entry point is `GraphAlgorithmSystemApplication` (wrong — it's `GraphappApplication`) and lists only 2 controllers and a `GraphServiceTest` test (neither list is accurate). Trust the code, not the README.
- 9 controllers: `GraphController`, `AlgorithmController`, `ExportController`, `UserController`, `UserProfileController`, `AdminDashboardController`, `ContributionController`, `AuthController`, `PublicController`. Algorithm services also include `GraphColoringService` and `LouvainCommunityService` beyond the README's list.
- Current tests: `AlgorithmServiceImplTest`, `AlgorithmContributionServiceImplTest`, `AlgorithmExecutionDispatcherTest`, `GraphGeneratorTest`, and `GraphappApplicationTests` (Spring context-load smoke test — needs a reachable DB/config to pass).
- Algorithm execution is bounded by config (`application.properties`): `app.algorithm.max-vertices=10000`, `max-edges=50000`, `timeout-seconds=60`. User-submitted code runs in a sandbox bounded by `app.sandbox.timeout-seconds=30` and `app.sandbox.memory-limit=256m` (`service/execution/CodeExecutionService`).
- API base path is `/api`. Swagger UI at `/swagger-ui.html`, OpenAPI docs at `/api-docs`. Docker healthcheck hits `/api-docs`.
- Auth already exists (JWT via `AuthController`/`UserController` + `app.jwt.*` config). The README's "TODO: Authentication" is stale — don't treat auth as unimplemented.
- The MySQL URL uses `createDatabaseIfNotExist=true`, so the `graph_db` database is auto-created; only the MySQL server + `graphuser`/`graphpass` credentials need to exist. DB creds/JWT secret are overridable via env (`DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`).

## Frontend commands (run from `frontend/`)

- `npm install` → `npm run dev` (port 3000, proxies `/api`).
- `npm run build` (Vite build), `npm run preview`.
- `npm run lint` runs ESLint with `--max-warnings 0` (fails on any warning). There is no separate typecheck step.
- Styling uses **Tailwind CSS** (`tailwind.config.js` + `postcss.config.js`, not obvious from `package.json`). Imports use the `@` alias → `frontend/src` (configured in `vite.config.js`).

## Conventions

- Package root is `com.graphapp`; layers are `controller / service / repository / model / dto / util / config`.
- Graph algorithms use the **JGraphT** library; `util/JGraphTConverter` and `util/GraphGenerator` bridge domain models to JGraphT.
- Match existing code style (Lombok-heavy, layered). Behavioral guidance lives in `CLAUDE.md` (kept separate, not duplicated here).
- `CLAUDE.md` is duplicated twice in the same file (the whole body appears twice) and has stray `""` quote lines at the top. Read past the duplication — the behavioral content is the same both times; nothing is hidden in the second copy.

<!-- CODEGRAPH_START -->
## CodeGraph

In repositories indexed by CodeGraph (a `.codegraph/` directory exists at the repo root), reach for it BEFORE grep/find or reading files when you need to understand or locate code:

- **MCP tool** (when available): `codegraph_explore` answers most code questions in one call — the relevant symbols' verbatim source plus the call paths between them, including dynamic-dispatch hops grep can't follow. Name a file or symbol in the query to read its current line-numbered source. If it's listed but deferred, load it by name via tool search.
- **Shell** (always works): `codegraph explore "<symbol names or question>"` prints the same output.

If there is no `.codegraph/` directory, skip CodeGraph entirely — indexing is the user's decision.
<!-- CODEGRAPH_END -->

## Quy tắc dùng Serena MCP + hiển thị diff

- Dùng Serena (`get_symbols_overview`, `find_symbol`, `find_referencing_symbols`,
  `find_implementations`) để định vị chính xác đoạn code cần sửa — KHÔNG đọc
  nguyên file bằng mắt để tìm.
- Sau khi định vị xong, dùng tool `edit` mặc định của OpenCode để ghi thay đổi,
  nhằm giữ giao diện diff trực quan cho người dùng theo dõi.
- Chỉ dùng `replace_symbol_body`/`insert_after_symbol`/`insert_before_symbol`
  của Serena trực tiếp khi thay đổi mang tính cấu trúc phức tạp (đổi tên symbol
  xuyên nhiều file, di chuyển method, chèn method mới vào đúng vị trí trong
  class...) mà `edit` khó xử lý chính xác bằng string match.
- LUÔN gọi `initial_instructions` của Serena đầu phiên trước khi bắt đầu task
  code đầu tiên.
- Cuối phiên làm việc lớn, hoặc khi phát hiện quy ước/kiến trúc mới của
  project, dùng `write_memory` để lưu lại cho các phiên sau.