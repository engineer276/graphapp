# AGENTS.md
## MCP-FIRST — áp dụng cho MỌI task (không chỉ task sửa code)
Trước khi đọc hoặc sửa BẤT KỲ file code nào trong repo này, làm theo quy trình:
1. Đầu mỗi task: gọi `mcp__serena_initial_instructions`.
2. Đọc context kiến trúc: gọi `mcp__codegraph_explore` (thay vì `read`/`grep` nguyên file).
3. Định sửa symbol: gọi `mcp__gitnexus_impact({target, direction:"upstream"})` xem blast radius; dừng nếu HIGH/CRITICAL.
4. Chỉ dùng `read`/`grep` native cho file NGOÀI phạm vi 2 tool trên: `.md`, config, log, binary, hoặc file <5 và đã biết chính xác path.
5. Trước commit: `mcp__gitnexus_detect_changes()`.

**Why:** codebase lớn (20 model, 11 controller, ~5000 symbol). Đọc trực tiếp bằng `read`/`grep` bỏ sót quan hệ symbol/dependency/execution-flow mà CodeGraph + GitNexus đã index — dễ sửa sai chỗ, gãy callsite. MCP trả context chính xác, rẻ và nhanh hơn.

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

## Bắt buộc gọi đủ cả 3 MCP server cho mọi task

Ba MCP server đã kết nối trong phiên này: **Serena**, **CodeGraph**, **GitNexus**.
Áp dụng cho MỌI task — kể cả task không đụng đến file code (hỏi đáp lý thuyết,
giải thích kiến trúc, review thuần đọc...) — không chỉ riêng task sửa file:

1. **Đầu MỖI task** (không phải chỉ đầu phiên): gọi `initial_instructions`
   (Serena) trước khi bắt đầu bất kỳ hành động nào của task đó.
2. **Trước khi trả lời/hiểu bối cảnh**: GitNexus `query({search_query: ...})`
   hoặc `context({name: ...})` — áp dụng cả với câu hỏi thuần lý thuyết, không
   chỉ khi sắp sửa file.
3. **Trước khi sửa bất kỳ symbol nào**: bắt buộc `impact({target, direction:
   "upstream"})` (GitNexus) — báo cáo blast radius, dừng lại nếu risk
   HIGH/CRITICAL.
4. **Khi đọc/ghi file thực tế**: dùng `codegraph_explore` (CodeGraph) làm
   nguồn đọc chính; sửa file bằng tool Serena (`find_symbol`,
   `replace_symbol_body`, `insert_after_symbol`...), không dùng
   `read/write/edit` gốc của OpenCode (theo quy tắc MCP-first ở đầu file, ưu tiên Serena/CodeGraph).
   - **Ngoại lệ vẫn giữ nguyên**: phạm vi nhỏ (dưới ~5 file) và đã biết chính
     xác path → được phép đọc thẳng bằng `read` hoặc Serena `find_symbol`,
     không bắt buộc gọi CodeGraph/GitNexus riêng cho bước đọc này (xem lại
     mục "GitNexus + CodeGraph" bên dưới, nguyên tắc #3 — KHÔNG bị hủy bỏ).
5. **Trước khi commit**: `detect_changes()` (GitNexus).

## Quy tắc Serena MCP — toàn quyền file, không còn qua tool gốc OpenCode

- **Lưu ý thực tế:** omp 18.0.10 không tắt native tool `read`/`write`/`edit`/
  `glob`/`grep` qua config (không có key `tools` disable) — chúng vẫn bật. Quy
  tắc MCP-first ở đầu file là quy trình BẮT BUỘC: agent không được lờ đi để xài
  native tool. Mọi thao tác đọc/tìm/sửa/ tạo file code (Java, JS/TS, config,
  docs...) — BẮT BUỘC ưu tiên tool của Serena: `read_file`, `create_text_file`,
  `list_dir`, `find_file`,
  `search_for_pattern`, `get_symbols_overview`, `find_symbol`,
  `find_referencing_symbols`, `find_implementations`, `replace_symbol_body`,
  `insert_after_symbol`, `insert_before_symbol`, `replace_content`,
  `replace_in_files`, `rename_symbol`, `safe_delete_symbol`.
- Với code có cấu trúc symbol (Java, TS...): LUÔN định vị bằng
  `get_symbols_overview`/`find_symbol` trước, không đọc nguyên file bằng mắt.
- KHÔNG còn giao diện diff tự động sau mỗi lần sửa (đặc thù của tool `edit` cũ,
  nay đã tắt). Nếu người dùng muốn xem thay đổi, dùng diff viewer thủ công của
  OpenCode (dựa trên snapshot git nội bộ, không phụ thuộc tool nào đã sửa).
- `execute_shell_command` đã bị loại khỏi bộ tool Serena
  (`excluded_tools` trong `.serena/project.yml`). MỌI lệnh shell (build, test,
  git, npm, mvn...) bắt buộc dùng `bash` gốc của OpenCode — không thử gọi
  Serena để chạy lệnh, tool đó không còn tồn tại trong phiên này.
- LUÔN gọi `initial_instructions` của Serena ngay đầu phiên, trước khi bắt đầu
  task code đầu tiên.
- Cuối phiên làm việc lớn, hoặc khi phát hiện quy ước/kiến trúc mới của
  project, dùng `write_memory` để lưu lại cho các phiên sau.
- File không phải dạng text (ảnh, PDF, binary, media, font, archive...) → Serena
  không đọc được nội dung — dùng khả năng đọc/xem trực tiếp của model (multimodal)
  thay vì gọi tool Serena cho các file này.

## CÁCH ÉP BUỘC MCP-FIRST (đã xác minh thực tế)

- **Nguyên nhân gốc:** omp 18.0.11 KHÔNG có config key nào để tắt native
  `read`/`write`/`edit`/`glob`/`grep` (schema `omp config list` chỉ có
  `glob.enabled`/`grep.enabled`/`bash.enabled`). `omp config set tools` →
  "Unknown setting". "MCP-first" chỉ là quy ước mềm ở trên → agent tự chọn và
  hay lờ đi để xài native tool. Không có cơ chế config/CLI bền vững ép ưu tiên MCP.
- **Lever đã chạy thực tế (khi gọi omp thủ công):** cờ `--tools=<list>` lọc Tool
  Inventory native. Test `omp --tools=read,grep` → native chỉ còn `read`+`grep`,
  TOÀN BỘ 47 device `xd://mcp__*` (Serena/CodeGraph/GitNexus) vẫn SỐNG (tool
  `write` còn lại chỉ là executor của `xd://`, không phải file writer);
  `edit`/`write`/`glob`/`bash` native đều bị gỡ.
- **Quan trọng — tại sao KHÔNG tự động được qua wrapper:** Orca (app chạy omp)
  khởi chạy omp bằng ĐƯỜNG DẪN TUYỆT ĐỐI (`C:\Users\Hieu\.bun\bin\omp.exe`) và
  PATH của process omp KHÔNG chứa `.local\bin`. Do đó mọi wrapper PATH / function
  `$PROFILE` / `--config` overlay đều bị bỏ qua — omp gốc vẫn chạy. Đã xác minh:
  process omp đang chạy có PATH thiếu `.local\bin`, và `omp.exe` bị khóa (đang
  dùng) nên không thay thế trực tiếp được (còn bị Orca ghi đè khi relaunch).
- **Cách ÉP BUỘC TỰ ĐỘNG DUY NHẤT (prompt-level):** vì không chặn được native
  tool ở tầng harness, quy tắc dưới đây là cơ chế tự động duy nhất có hiệu lực —
  agent PHẢI tuân theo trên mọi task, không cần gõ cờ:
  - Trên code đã index (Java/JS/TS, config, docs, `.md`): native `read`/`write`/
    `edit`/`glob`/`grep` BỊ CẤM. Mọi đọc/tìm/sửa PHẢI qua `xd://mcp__serena_*` /
    `xd://mcp__codegraph_*` / `xd://mcp__gitnexus_*`.
  - Chỉ dùng native khi: file không phải text (ảnh/PDF/binary), hoặc file nằm
    ngoài phạm vi 2 tool index (log, `.git`, build output) và đã biết chính xác path.
  - Nếu task bắt buộc cần `bash` (build/test/git — Serena `execute_shell_command`
    đã bị loại), dùng native `bash`; đây là trường hợp duy nhất native được phép.
- **Dành cho người dùng (tùy chọn, chỉ khi gọi omp từ terminal tay):** để tự động
  cả khi mở terminal riêng, thêm `set PATH=C:\Users\Hieu\.local\bin;%PATH%` trước
  mỗi lời gọi `omp` (wrapper tại `.local\bin/omp` sẽ chèn `--tools=read,grep`).
  Không áp dụng được cho phiên omp do Orca khởi tạo.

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

<!-- gitnexus:start -->
# GitNexus — Code Intelligence

This project is indexed by GitNexus as **graphapp** (4844 symbols, 9814 relationships, 300 execution flows). Use the GitNexus MCP tools to understand code, assess impact, and navigate safely.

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
