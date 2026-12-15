# AGENTS.md
## MCP-FIRST — áp dụng cho MỌI task (không chỉ task sửa code)
Trước khi đọc hoặc sửa BẤT KỲ file code nào trong repo này, làm theo quy trình:
1. Đọc context kiến trúc: gọi `codegraph_explore` (thay vì `read`/`grep` nguyên file).
2. Trước khi sửa symbol: tra call path + blast radius của symbol đó bằng `codegraph_explore` và báo phạm vi ảnh hưởng cho người dùng; dừng lại nếu ảnh hưởng rộng.
3. Chỉ dùng `read`/`grep` native cho file NGOÀI phạm vi index: file không phải text (binary/ảnh/PDF), log/build output, `.md`/`.sql`, hoặc file <5 và đã biết chính xác path.
4. Trước commit: `git status` + `git diff` xác nhận thay đổi chỉ chạm đúng phạm vi dự kiến.

**Why:** codebase lớn (20 model, 11 controller, ~5000 symbol). Đọc trực tiếp bằng `read`/`grep` bỏ sót quan hệ symbol/dependency/execution-flow mà CodeGraph đã index — dễ sửa sai chỗ, gãy callsite. MCP trả context chính xác, rẻ và nhanh hơn.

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
- Full stack (recommended): `run.bat` (Windows) / `run.sh` (Linux) → `docker-compose up -d --build`. Requires Docker.
- **`run.sh` / `run.bat` do NOT build the code-execution sandbox images.** User-submitted algorithm code runs in isolated per-language Docker containers (`graph-sandbox-java/python/cpp`). Build them once first:
  - `docker compose --profile sandbox build` (images: `graph-sandbox-java:latest`, `graph-sandbox-python:latest`, `graph-sandbox-cpp:latest`).
  - Defined under `profiles: ["sandbox"]` in `docker-compose.yml`, built from `docker/sandbox/Dockerfile.*`. The backend spawns them via the **mounted Docker socket** (`/var/run/docker.sock`), so a host Docker daemon is required — they are not part of the normal `up` build.

Local (non-Docker) runs need a running MySQL 8.0 with DB `graph_db`, user `graphuser`/`graphpass` (defaults in `src/main/resources/application.properties`).

## Facts that are easy to get wrong

- **Entry point is `com.graphapp.GraphappApplication`**, not `GraphAlgorithmSystemApplication` as the README claims.
- **Lombok is in use** (`@Getter/@Setter/@Builder` etc. on entities/DTOs). Keep using Lombok rather than hand-writing getters/setters.
- **JPA `ddl-auto=update`** — schema is auto-generated/migrated from `@Entity` classes. There are no Flyway/Liquibase migrations; do not add manual DDL unless intentional. (`init-mysql.sql` is informational.)
- **The README is stale and partly in Vietnamese** — it claims the entry point is `GraphAlgorithmSystemApplication` (wrong — it's `GraphappApplication`) and lists only 2 controllers and a `GraphServiceTest` test (neither list is accurate). Trust the code, not the README.
- **11 controllers** (not 9 as earlier versions claimed — `NotificationController` and `UploadController` were added): `AuthController`, `AdminDashboardController`, `AlgorithmController`, `ContributionController`, `ExportController`, `GraphController`, `NotificationController`, `PublicController`, `UploadController`, `UserController`, `UserProfileController`.
- Algorithm services beyond the README's list: `GraphColoringService`, `LouvainCommunityService`.
- Current tests: `AlgorithmServiceImplTest`, `AlgorithmContributionServiceImplTest`, `AlgorithmExecutionDispatcherTest`, `CodeExecutionServiceTest`, `GraphGeneratorTest`, and `GraphappApplicationTests` (Spring context-load smoke test — needs a reachable DB/config to pass).
- Algorithm execution is bounded by config (`application.properties`): `app.algorithm.max-vertices=10000`, `max-edges=50000`, `timeout-seconds=60`. User-submitted code runs in a sandbox bounded by `app.sandbox.timeout-seconds=30` and `app.sandbox.memory-limit=256m` (`service/execution/CodeExecutionService`).
- API base path is `/api`. Swagger UI at `/swagger-ui.html`, OpenAPI docs at `/api-docs`. Docker healthcheck hits `/api-docs`.
- Auth already exists (JWT via `AuthController`/`UserController` + `app.jwt.*` config). The README's "TODO: Authentication" is stale — don't treat auth as unimplemented.
- The MySQL URL uses `createDatabaseIfNotExist=true`, so the `graph_db` database is auto-created; only the MySQL server + `graphuser`/`graphpass` credentials need to exist. DB creds/JWT secret are overridable via env (`DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`).
- CORS defaults allow `http://localhost:3000` and `http://localhost:5173` (Vite dev server). The Docker compose overrides to a different set for production.
- DB connection-pool (Hikari) defaults: max 10, min idle 5. Overridable via env in Docker compose.

## Frontend commands (run from `frontend/`)

- `npm install` → `npm run dev` (port 3000, proxies `/api`).
- `npm run build` (Vite build), `npm run preview`.
- `npm run lint` runs ESLint with `--max-warnings 0` (fails on any warning). There is no separate typecheck step.
- Styling uses **Tailwind CSS** (`tailwind.config.js` + `postcss.config.js`). The Tailwind config defines an app-wide dark design system with `night`/`accent`/`ink` color tokens. Imports use the `@` alias → `frontend/src` (configured in `vite.config.js`).
- Runtime deps include: React Router, Zustand (state), Axios (API calls), Monaco Editor (code editor), Cytoscape (graph viz), Recharts, react-hot-toast.

## Conventions

- Java package root is `com.graphapp`; layers are `controller / service / repository / model / dto / util / config`.
- Service layer has **interfaces + impls** (e.g. `GraphService` interface, no `GraphServiceImpl` though — some services are direct classes). Pattern is inconsistent, match what the specific module does.
- Algorithm services live under `service/algorithm/`, execution/sandbox code under `service/execution/`.
- Graph algorithms use the **JGraphT** library; `util/JGraphTConverter` and `util/GraphGenerator` bridge domain models to JGraphT.
- Models/entities: `Graph`, `Vertex`, `Edge`, `AlgorithmExecution`, `AlgorithmDefinition`, `User`, `Role`, `ActivityLog`, `Notification`, etc. (20 model classes).
- Nine JPA repositories mirror the main entities.
- Match existing code style (Lombok-heavy, layered). Behavioral guidance lives in `CLAUDE.md` — it is duplicated twice in the same file (the whole body appears twice) with stray `""` quote lines at the top. Read past the duplication; nothing is hidden in the second copy.

## Model execution — Oh My Pi (omp)

Mọi skill, tool, và tác vụ agent trong repo này đều phải chạy qua **Oh My Pi
(omp)** và dùng model do omp định tuyến — không gọi thẳng provider/model khác
ngoài cấu hình của omp.

- Model được chọn theo **role** trong `~/.omp/agent/config.yml`
  (`modelRoles.default`, `.smol`, `.slow`, `.plan`, `.task`, `.advisor`, ...),
  không hardcode tên model/provider trong code hay script của repo.
- Muốn đổi model cho một role cụ thể: sửa `modelRoles` trong
  `~/.omp/agent/config.yml`, hoặc dùng `/model` giữa phiên — không tạo cấu
  hình model song song bên ngoài omp.
- Provider tuỳ chỉnh (nếu có) khai báo trong `~/.omp/agent/models.yml`, verify
  bằng `omp models <provider>` trước khi gán vào role.

## MCP server của project: CodeGraph (duy nhất)

Repo này chỉ dùng **một** MCP server: **CodeGraph** — knowledge graph SQLite của
symbol/edge/file, một lần gọi `codegraph_explore` trả về source verbatim + call
path + tóm tắt blast radius.

> Serena và GitNexus đã được gỡ khỏi **MCP config, skills và memories** của repo
> (CLI global cũng đã uninstall). Không gọi `mcp__serena_*` / `mcp__gitnexus_*` — chúng
> không còn tồn tại trong phiên.

- **Đăng ký:** `.mcp.json`, `.omp/mcp.json`, `.gemini/settings.json`, `opencode.jsonc`.
- **Cài đặt:** `npm i -g @colbymchenry/codegraph`; server chạy bằng
  `codegraph serve --mcp` do agent/harness tự khởi chạy — **không chạy tay**.
- **Index:** `.codegraph/` (local từng máy, đã gitignore). Nếu chưa có index, nhờ
  người dùng chạy `codegraph init` — agent **không tự index**.
- **Tool chính:** `codegraph_explore` (thay `read`/`grep` trên code đã index).

**Quy tắc dùng:** trên code đã index (Java/JS/TS, config) → gọi `codegraph_explore`
TRƯỚC `read`/`grep`, kể cả khi task trông đơn giản. Đọc/ghi file thực tế vẫn bằng
tool file của harness (`read`/`edit`/`write`) — CodeGraph là index **read-only**,
không sửa file, không rename graph-aware.

**Ngoại lệ dùng native:** file không phải text (ảnh/PDF/binary), log/`.git`/build
output, hoặc phạm vi <5 file đã biết chính xác path (metadata + over-fetch của
index đắt hơn Read thẳng ~30%).

**Giới hạn cần biết:** CodeGraph không phủ `.md`/docs/migration ngoài danh sách
ngôn ngữ, không có execution-flow, không có `detect_changes`. Với `.md`/`.sql`
dùng `read`/`grep`; trước khi commit tự kiểm bằng `git status` + `git diff`.

**Vì sao quy tắc này vẫn cần thiết (đã xác minh):** omp không có config key để tắt
native `read`/`write`/`edit`/`glob`/`grep` (schema `omp config list` chỉ có
`glob.enabled`/`grep.enabled`/`bash.enabled`). MCP-first là quy ước prompt-level,
không phải enforcement. Mọi lệnh shell (build/test/git/npm/mvn) dùng native `bash`.

## Quyền chạy lệnh shell (bash permission)

Tool `bash` của phiên này chạy theo chính sách **mặc định cho phép, có denylist tường minh** cho các lệnh phá hoại/không thể hoàn tác. Đây là giới hạn ở tầng config, không phải quy ước — KHÔNG được cố lách qua bằng lệnh tương đương, kể cả khi task có vẻ cần đến chúng; gặp trường hợp này thì dừng lại, giải thích cho người dùng và nhờ họ tự chạy tay.

```json
"permission": {
  "external_directory": "allow",
  "bash": {
    "*": "allow",
    "format *": "deny",
    "diskpart*": "deny",
    "fdisk*": "deny",
    "mkfs*": "deny",
    "bcdedit*": "deny",
    "reg delete*": "deny",
    "net user *": "deny",
    "net localgroup *": "deny",
    "cipher /w*": "deny",
    "git push --force*": "deny",
    "iwr * | iex*": "deny"
  }
}
```

- **`external_directory: allow`** — được phép đọc/ghi ngoài thư mục project khi task thực sự cần (thư viện dùng chung, config hệ thống...), nhưng ưu tiên ở trong repo nếu không có lý do rõ ràng phải ra ngoài.
- **`bash: "*": allow`** — mọi lệnh shell được phép mặc định (build, test, git, npm, mvn, docker...), **trừ** danh sách deny bên dưới.
- **Luôn bị chặn** (phá partition/ổ đĩa, boot-critical, không thể khôi phục, hoặc phá tài khoản/bảo mật):
  - `format *`, `diskpart*`, `fdisk*`, `mkfs*` — format/phân vùng ổ đĩa.
  - `bcdedit*` — cấu hình boot của Windows.
  - `reg delete*` — xoá registry key.
  - `net user *`, `net localgroup *` — quản lý tài khoản/nhóm Windows.
  - `cipher /w*` — xoá sạch (secure-wipe) vùng đĩa trống.
  - `git push --force*` — force push (phá lịch sử trên branch dùng chung).
  - `iwr * | iex*` — pattern tải-và-chạy mã từ xa qua PowerShell.
- Nếu task có vẻ cần một trong các lệnh trên: **dừng lại, giải thích lý do**, rồi nhờ người dùng tự chạy — không tìm cách né bằng lệnh khác cùng mục đích (ví dụ không thay `format` bằng vòng lặp `Remove-Item`, không thay `--force` bằng biến thể khác của force push).

<!-- CODEGRAPH_START -->
## CodeGraph

Repo này được index bởi CodeGraph (`.codegraph/` tồn tại).

- LUÔN gọi `codegraph_explore` (hoặc lệnh shell `codegraph explore "<câu hỏi/tên symbol>"`) TRƯỚC KHI đọc file bằng `read`/grep/find, và trước khi sửa bất kỳ file nào (`edit`/`write`/`bash`) — kể cả khi task trông đơn giản hoặc bạn nghĩ đã biết code nằm ở đâu.
- Chỉ bỏ qua bước này nếu không có thư mục `.codegraph/`.

<!-- CODEGRAPH_END -->
