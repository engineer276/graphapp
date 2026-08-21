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

## Quy tắc dùng Serena MCP + hiển thị diff

- Dùng Serena (`get_symbols_overview`, `find_symbol`, `find_referencing_symbols`, `find_implementations`) để định vị chính xác đoạn code cần sửa — KHÔNG đọc nguyên file bằng mắt để tìm.
- Sau khi định vị xong, dùng tool `edit` mặc định của OpenCode để ghi thay đổi, nhằm giữ giao diện diff trực quan cho người dùng theo dõi.
- Chỉ dùng `replace_symbol_body`/`insert_after_symbol`/`insert_before_symbol` của Serena trực tiếp khi thay đổi mang tính cấu trúc phức tạp (đổi tên symbol xuyên nhiều file, di chuyển method, chèn method mới vào đúng vị trí trong class...) mà `edit` khó xử lý chính xác bằng string match.
- LUÔN gọi `initial_instructions` của Serena đầu phiên trước khi bắt đầu task code đầu tiên.
- Cuối phiên làm việc lớn, hoặc khi phát hiện quy ước/kiến trúc mới của project, dùng `write_memory` để lưu lại cho các phiên sau.
- File không phải dạng text (ảnh, PDF, binary, media, font, archive...) → KHÔNG dùng Serena (`get_symbols_overview`/`find_symbol`/...) để định vị hay đọc, vì Serena chỉ hiểu được symbol trong source code text. Đọc trực tiếp file đó bằng model qua tool `read`/`view`.

## GitNexus + CodeGraph — chia vai bổ trợ

**Đây là phần quy tắc tuỳ biến, đặt cố ý NGOÀI hai marker block tự sinh bên dưới** (`<!-- CODEGRAPH_START/END -->` và `<!-- gitnexus:start/end -->`). Cả hai block đó bị ghi đè mỗi lần `codegraph init -i` / `gitnexus analyze` chạy lại, nên đừng sửa tay bên trong chúng — mọi quy tắc phối hợp giữa hai tool sống ở đây thay vì trong đầu người dùng hay trong memory riêng của agent.

Hai tool không thay thế nhau — chúng thay thế hai thao tác khác nhau:

| | CodeGraph | GitNexus |
|---|---|---|
| Thay thế | `Read` | `Grep` |
| Trả về | Structure + **source verbatim nguyên file** (~17kB/call) | Structure thuần (~1–3kB), source ở mức symbol nếu thêm cờ `--content` |
| Watcher | Có, ~500ms — bắt kịp file vừa ghi | Không có — có thể trả code **cũ** ngay sau khi ghi file |
| Phủ `.md` / `.sql` / migration | Không | Có |
| Cờ "no covering tests" | Có | Không |
| Execution flow / Cypher tự do | Không | Có |

**Nguyên tắc chọn tool theo loại việc, không theo sở thích:**

1. **Khám phá / thiết kế / review / audit kiến trúc** (đọc nhiều, không sửa code) → ưu tiên **GitNexus** (`query`, `context`, `explain`, và Cypher tự do qua CLI/MCP). Rẻ hơn đáng kể và là nguồn duy nhất thấy được `.md`, `.sql`, migration — CodeGraph mù hoàn toàn với các loại file này.
2. **Implement / sửa bug** (đang ghi file liên tục) → chuyển sang **CodeGraph** (`codegraph_explore`). GitNexus không có watcher nên ngay sau khi một file vừa được ghi, `context`/`query` của nó có thể vẫn trả về nội dung cũ — nguy hiểm nhất đúng lúc đang sửa code. CodeGraph theo kịp nhịp ghi file.
3. **Phạm vi nhỏ (dưới ~5 file) và đã biết chính xác path** → đọc thẳng bằng `read` (hoặc Serena `find_symbol`), đừng gọi index. Ở scope nhỏ, metadata và over-fetch của cả hai index đắt hơn Read thẳng khoảng 30%.
4. **File không phải dạng text** (ảnh, PDF, file binary, media, font, archive...) → KHÔNG đưa qua CodeGraph/GitNexus để index/query. Cả hai chỉ xử lý được nội dung text (source code, `.md`, `.sql`...); đọc trực tiếp file đó bằng model qua tool `read`/`view` (model tự đọc/xem nội dung, kể cả ảnh) thay vì cố index.

**Trình tự áp dụng cho một task điển hình:**
1. Trước khi lên kế hoạch/hiểu bối cảnh: dùng GitNexus `query({search_query: ...})` hoặc `context({name: ...})` để nắm kiến trúc, execution flow liên quan, và mọi `.md`/`.sql`/migration liên quan — không đọc nguyên file bằng CodeGraph ở bước này.
2. Trước khi sửa bất kỳ symbol nào (không đổi so với quy tắc gốc bên dưới): bắt buộc `impact({target, direction: "upstream"})` của GitNexus, báo cáo blast radius; dừng lại và cảnh báo người dùng nếu risk là HIGH/CRITICAL.
3. Khi bắt đầu ghi/sửa file: nguồn đọc chính chuyển sang `codegraph_explore` (CodeGraph) — không dùng GitNexus để đọc lại code vừa sửa trong cùng phiên, vì có thể dính cache cũ.
4. Trước khi commit: `detect_changes()` (GitNexus) để xác nhận thay đổi chỉ chạm đúng phạm vi dự kiến; so sánh với `main` khi cần review kỹ: `detect_changes({scope: "compare", base_ref: "main"})`.

**Bẫy cần tránh khi dùng Cypher của GitNexus:**
- KHÔNG BAO GIỜ `RETURN f` hay `RETURN fn` — node chứa property `content` là toàn bộ nội dung file, một query 2 dòng có thể tốn cả chục kB. Luôn liệt kê property cụ thể, ví dụ `RETURN f.filePath`.
- Query bằng **tên định danh thật** (package/type/func/file cụ thể trong repo này, ví dụ `GraphColoringService`, `JGraphTConverter`), không dùng từ khái niệm mơ hồ — dễ match nhầm sang class/service không liên quan.
- Nhớ luôn chỉ định repo (`-r <REPO>` / tham số tương đương) khi registry có nhiều repo.

## Oh My OpenAgent (omo) — routing model theo skill

**Mọi skill dùng trong project này (kể cả skill nội bộ đặt trong `.opencode/`/`.claude/skills/`) phải chọn model qua *category* của omo, KHÔNG hardcode `model` cứng trong từng skill.** Lý do: hardcode model trong skill làm mất fallback chain, mất khả năng đổi provider tập trung một chỗ, và không được hưởng benefit của `runtime_fallback`/`model_capabilities` mà omo quản lý ở tầng config.

Cấu hình sống ở `.opencode/oh-my-openagent.json[c]` (hoặc `oh-my-opencode.json[c]` cho bản cũ), không sửa trực tiếp trong từng file skill. Khi định nghĩa/sửa một skill trong `skills.<tên-skill>` của file config đó, gán field `category` (kế thừa model từ category) thay vì field `model` riêng — trừ trường hợp skill đó thật sự cần một model cố định khác biệt hẳn phần còn lại của project.

**Mapping category theo bản chất công việc trong repo này** (điều chỉnh lại nếu bạn có provider/ngân sách khác):

| Loại việc trong repo | Category omo | Vì sao |
|---|---|---|
| Sửa/viết code backend Spring Boot (service, controller, JPA, sandbox execution logic) | `unspecified-high` hoặc `deep` | Việc chạm nhiều layer (`controller/service/repository`), cần suy luận cẩn thận, rủi ro breaking cao hơn |
| Review kiến trúc, đánh giá blast radius trước khi sửa symbol (bước `impact` của GitNexus ở trên) | `ultrabrain` | Cần reasoning sâu về execution flow, không phải việc gõ code |
| Code frontend (React/Tailwind, component, style theo `night`/`accent`/`ink` token) | `visual-engineering` | Việc UI/UX, category này mặc định dùng model mạnh về thị giác/thiết kế |
| Sửa nhỏ, an toàn, phạm vi hẹp (đổi 1 config value, fix typo, bump version trong `docker-compose.yml`, `application.properties`) | `quick` | Việc rẻ, rủi ro thấp, không cần model mạnh |
| Viết/sửa tài liệu (README, AGENTS.md, CLAUDE.md, comment, changelog) | `writing` | Category chuyên cho prose/docs |
| Việc chưa rơi vào các nhóm trên | `unspecified-low` | Mặc định an toàn cho task chung, effort thấp |

**Cách áp dụng:**
- Khi gọi `task()` để delegate một phần việc, chọn category theo bảng trên thay vì đoán model.
- Khi cấu hình `skills.<tên-skill>` trong `oh-my-openagent.json[c]`, ưu tiên field kế thừa category; chỉ set `model` tường minh cho skill nếu có lý do rõ ràng (ví dụ skill đó luôn cần một model rất cụ thể không phụ thuộc ngữ cảnh).
- Sau khi đổi config, chạy `bunx oh-my-opencode doctor --verbose` để xác nhận model thực sự được resolve đúng như kỳ vọng (đặc biệt vì `variant`/`reasoningEffort` có thể bị normalize khác đi tuỳ model).
- Nếu cần đổi model dự phòng khi provider lỗi, khai báo `fallback_models` ở cấp category thay vì cấp từng skill, để mọi skill dùng chung category đó thừa hưởng cùng fallback chain.

<!-- CODEGRAPH_START -->
## CodeGraph

Repo này được index bởi CodeGraph (`.codegraph/` tồn tại).

- LUÔN gọi `codegraph_explore` (hoặc lệnh shell `codegraph explore "<câu hỏi/tên symbol>"`) TRƯỚC KHI đọc file bằng `read`/grep/find, và trước khi sửa bất kỳ file nào (`edit`/`write`/`bash`) — kể cả khi task trông đơn giản hoặc bạn nghĩ đã biết code nằm ở đâu.
- Chỉ bỏ qua bước này nếu không có thư mục `.codegraph/`.

<!-- CODEGRAPH_END -->

<!-- gitnexus:start -->
# GitNexus — Code Intelligence

This project is indexed by GitNexus as **graphapp** (3734 symbols, 8161 relationships, 300 execution flows). Use the GitNexus MCP tools to understand code, assess impact, and navigate safely.

> Index stale? Run `node .gitnexus/run.cjs analyze` from the project root — it auto-selects an available runner. No `.gitnexus/run.cjs` yet? `npx gitnexus analyze` (npm 11 crash → `npm i -g gitnexus`; #1939).

## Always Do

- **MUST run impact analysis before editing any symbol.** Before modifying a function, class, or method, run `impact({target: "symbolName", direction: "upstream"})` and report the blast radius (direct callers, affected processes, risk level) to the user.
- **MUST run `detect_changes()` before committing** to verify your changes only affect expected symbols and execution flows. For regression review, compare against the default branch: `detect_changes({scope: "compare", base_ref: "feature/algorithm-compare"})`.
- **MUST warn the user** if impact analysis returns HIGH or CRITICAL risk before proceeding with edits.
- When exploring unfamiliar code, use `query({search_query: "concept"})` to find execution flows instead of grepping. It returns process-grouped results ranked by relevance.
- When you need full context on a specific symbol — callers, callees, which execution flows it participates in — use `context({name: "symbolName"})`.
- For security review, `explain({target: "fileOrSymbol"})` lists taint findings (source→sink flows; needs `analyze --pdg`).

## Never Do

- NEVER edit a function, class, or method without first running `impact` on it.
- NEVER ignore HIGH or CRITICAL risk warnings from impact analysis.
- NEVER rename symbols with find-and-replace — use `rename` which understands the call graph.
- NEVER commit changes without running `detect_changes()` to check affected scope.

## Resources

| Resource | Use for |
|----------|---------|
| `gitnexus://repo/graphapp/context` | Codebase overview, check index freshness |
| `gitnexus://repo/graphapp/clusters` | All functional areas |
| `gitnexus://repo/graphapp/processes` | All execution flows |
| `gitnexus://repo/graphapp/process/{name}` | Step-by-step execution trace |

## CLI

| Task | Read this skill file |
|------|---------------------|
| Understand architecture / "How does X work?" | `.claude/skills/gitnexus/gitnexus-exploring/SKILL.md` |
| Blast radius / "What breaks if I change X?" | `.claude/skills/gitnexus/gitnexus-impact-analysis/SKILL.md` |
| Trace bugs / "Why is X failing?" | `.claude/skills/gitnexus/gitnexus-debugging/SKILL.md` |
| Rename / extract / split / refactor | `.claude/skills/gitnexus/gitnexus-refactoring/SKILL.md` |
| Tools, resources, schema reference | `.claude/skills/gitnexus/gitnexus-guide/SKILL.md` |
| Index, status, clean, wiki CLI commands | `.claude/skills/gitnexus/gitnexus-cli/SKILL.md` |

<!-- gitnexus:end -->
