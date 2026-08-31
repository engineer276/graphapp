# Kiến trúc — Graph Algorithm System

> Tài liệu kiến trúc rút từ mã nguồn thực tế. Xác minh qua `src/main/java/com/graphapp/**`,
> `frontend/src/`, `pom.xml`, `docker-compose.yml`, `application.properties`.
> README cũ một phần lỗi thời (entry point, số controller) — tài liệu này dùng mã nguồn làm chuẩn.

---

## 1. Tổng quan

Hai build độc lập, **không** phải monorepo dùng chung toolchain:

| Build | Công nghệ | Vị trí | Port |
|---|---|---|---|
| **Backend** | Spring Boot 3.2.1 / Java 17 / Maven | repo root (`pom.xml`, `src/`) | 8080 |
| **Frontend** | Vite 5 + React 18 | `frontend/` (riêng `package.json`) | 3000 (dev), 80 (docker) |

Frontend dev server proxy `/api` → `localhost:8080`. Entry point backend là
`com.graphapp.GraphappApplication` (không phải `GraphAlgorithmSystemApplication`
như README cũ claim).

Backend dùng **JGraphT 1.5.2** làm thư viện thuật toán đồ thị cốt lõi; đồ thị
domain (`Graph`/`Vertex`/`Edge`) chuyển đổi qua `util/JGraphTConverter`.

---

## 2. Sơ đồ thành phần (Component Diagram)

```
┌──────────────────────────────────────────────────────────────────────┐
│                         Frontend (Vite + React 18)                   │
│  Pages (Login, GraphBuilder, GraphViewer,                            │
│         Contributor: AlgorithmEditor/List, Admin: Dashboard/Review)  │
│  Components: GraphCanvas (Cytoscape), ResultsViewer, PlaybackPanel,  │
│              AlgorithmPanel, Monaco code editor, ExportToolbar        │
│  State: Zustand (authStore, graphStore, notificationStore)            │
│  HTTP: Axios → /api (proxy → backend)                                 │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ HTTPS/HTTP (JWT in Authorization)
┌───────────────────────────────▼──────────────────────────────────────┐
│              Backend (Spring Boot 3.2, port 8080)                      │
│                                                                       │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ Controllers (11)                                                 │  │
│  │  Auth, User, UserProfile, Graph, Algorithm, Contribution,       │  │
│  │  Export, Upload, Notification, Public, AdminDashboard            │  │
│  └───────────────┬──────────────────────────────────────────────────┘  │
│                  │ @PreAuthorize (USER / CONTRIBUTOR / ADMIN)           │
│  ┌───────────────▼──────────────────────────────────────────────────┐  │
│  │ SecurityConfig + JwtAuthenticationFilter (stateless, BCrypt)     │  │
│  └───────────────┬──────────────────────────────────────────────────┘  │
│  ┌───────────────▼──────────────────────────────────────────────────┐  │
│  │ Service layer                                                   │  │
│  │  - Algorithm services (JGraphT): ShortestPath, MST, MaxClique,    │  │
│  │    PageRank, GraphColoring, Louvain, Traversal, CPSolver,        │  │
│  │    ConstrainedClustering                                        │  │
│  │  - Execution: AlgorithmExecutionDispatcher → CodeExecutionService│  │
│  │  - Auth/User/Graph/ImportExport/Contribution/Notification/...    │  │
│  └───────┬───────────────────────────────────────────────┬──────────┘  │
│          │                                          │                    │
│  ┌───────▼──────────────┐        ┌─────────────────▼──────────────┐    │
│  │ Repositories (9, JPA) │        │ SandboxExecutionEngine           │    │
│  │  Hikari pool           │        │  docker run --network none …    │    │
│  └───────────┬────────────┘        │  graph-sandbox-{java,py,cpp}    │    │
│              │                      └─────────────┬──────────────────┘    │
└──────────────┼──────────────────────────────────────┼───────────────────┘
               │                                      │ Docker socket
       ┌───────▼──────────┐                ┌─────────▼─────────────┐
       │   MySQL 8.0       │                │  Sandbox containers     │
       │   graph_db        │                │  (network=none, 256m,   │
       │   ddl-auto=update │                │   1 cpu, 128 pids, 30s) │
       └───────────────────┘                └─────────────────────────┘
```

---

## 3. Lớp Backend (Backend Layers)

Package root `com.graphapp`. Các lớp theo quy ước Spring:

| Lớp | Package | Vai trò |
|---|---|---|
| `controller` | 11 REST controllers | Endpoint `/api/**`, validation `@Valid`, `@PreAuthorize` |
| `service` | interface + impl (không nhất quán) | Business logic; một số class trực tiếp (như `AuthService`, `GraphService`) |
| `service/algorithm` | thuật toán JGraphT | `ShortestPathService`, `MSTService`, `MaxCliqueService`, `PageRankService`, `GraphColoringService(+Impl)`, `LouvainCommunityService(+Impl)`, `TraversalService`, `CPSolverService`, `ConstrainedClusteringService`, `ClusteringService`, `CcPlusPlusAlgorithm`; `comparison` (`AlgorithmComparisonService`, `ComparisonMetricExtractor`, `ComparisonRequestValidator`, `QualityMetricDescriptor`) |
| `service/execution` | sandbox + dispatch | `AlgorithmExecutionDispatcher`, `CodeExecutionService`, `SandboxExecutionEngine`, `TestCaseRunner`, `SandboxResult` |
| `repository` | 9 JPA repositories | Data access (Hikari pool) |
| `model` | 21 model classes (entity + enum + embeddable) | `Graph`, `Vertex`, `Edge`, `User`, `Role`, `AlgorithmDefinition`, `AlgorithmExecution`, `TestCase`, `InputParameter`, `RoleUpgradeRequest`, `ActivityLog`, `Notification`, `Language`, `GraphType`, `GraphModelType`, `VisualizationType`, `ApprovalStatus`, `UpgradeStatus`, `UserStatus`, `ActivityAction`, `AlgorithmSource` |
| `dto` | request/response DTOs | `AlgorithmRequest`, `AlgorithmResult`, `AlgorithmStep`, `AuthRequest/Response`, `GraphDTO`, `CodeExecutionResult`, `ComparisonResult`, `ComparisonRequest`, `ComparisonCandidate`, `ComparisonEntry`, `BetterIs` (Lombok `@Builder`) |
| `util` | bridge | `JGraphTConverter` (domain ↔ JGraphT graph), `GraphGenerator` (sinh đồ thị), `ComparisonUtils` |
| `config` | `SecurityConfig`, `JwtAuthenticationFilter`, `OpenApiConfig`, `DataSeeder`, `DataCleaner` | Wiring + bootstrap data |

Quy ước: Lombok-heavy (`@Getter/@Setter/@Builder/@RequiredArgsConstructor`); service có interface+impl ở một số nơi (`GraphColoringService`+`Impl`, `LouvainCommunityService`+`Impl`, `UserService`+`Impl`, `AdminDashboardService`+`Impl`, `ActivityLogService`+`Impl`, `NotificationService`+`Impl`, `AlgorithmContributionService`+`Impl`), nhưng một số service là class trực tiếp (`AuthService`, `GraphService`, `MSTService`, `ShortestPathService`…). Match theo module khi sửa.

---

## 4. Mô hình dữ liệu (ER)

```
users 1───* graphs 1───* vertices
                1───* edges
        (Edge.source → Vertex, Edge.target → Vertex)

users 1───* algorithm_definitions
                    *─── test_cases (JSON column)
                    *─── input_parameters (JSON column)
        (AlgorithmDefinition.submittedBy → User, .reviewedBy → User)

users 1───* algorithm_executions
users 1───* activity_logs
users 1───* notifications
users 1───* role_upgrade_requests
```

Entity chính:

- **`User`** — `id, email, username, password (BCrypt), displayName, role (enum), status (enum), createdAt, lastActiveAt`.
- **`Graph`** — `id, name, userId, type (DIRECTED/UNDIRECTED), modelType, layoutStyle, weighted, vertexCount, edgeCount, createdAt`. `vertices` + `edges` là `@OneToMany` **EAGER** (lưu ý hiệu năng — xem §11).
- **`Vertex`** — `id, graph, label, positionX, positionY`.
- **`Edge`** — `id, graph, source (Vertex), target (Vertex), weight`.
- **`AlgorithmDefinition`** — `id, name, source (BUILTIN/CONTRIBUTED), builtinServiceName, language, sourceCode (TEXT), testCases (JSON), description, category, visualizationType, timeComplexity, spaceComplexity, supportedGraphTypes (JSON), inputParameters (JSON), processingLogic (TEXT), visualizationConfig (JSON), status (ApprovalStatus), submittedBy, reviewedBy, reviewFeedback, qualityRating, createdAt, updatedAt`.
- **`AlgorithmExecution`** — log kết quả chạy thuật toán.
- **`TestCase`**, **`InputParameter`** — embeddable JSON trong `AlgorithmDefinition`.
- **`RoleUpgradeRequest`** — luồng xin nâng vai (User → Contributor).
- **`ActivityLog`** — audit (action, userId, …).
- **`Notification`** — thông báo per-user hoặc per-role.

9 repositories mirror các entity chính. **Không có Flyway/Liquibase** — schema tự sinh từ `@Entity` qua `spring.jpa.hibernate.ddl-auto=update`.

---

## 5. Xác thực & Phân quyền (Auth & Security)

### Luồng JWT
1. Client `POST /api/auth/login` → `AuthService.login` kiểm tra email + BCrypt → sinh JWT qua `JwtService` → trả `AuthResponse{token, user}`.
2. Mọi request kế tiếp mang `Authorization: Bearer <jwt>`.
3. `JwtAuthenticationFilter` (đứng trước `UsernamePasswordAuthenticationFilter`) parse token → nạp `Authentication` vào `SecurityContext`.
4. `SecurityConfig`: stateless (`SessionCreationPolicy.STATELESS`), CSRF disable (vì JWT), CORS cho frontend origins.

### Ma trận phân quyền (URL pattern → role)
| Pattern | Quyền |
|---|---|
| `/api/auth/**`, `/api/public/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`, `/api-docs/**`, `/actuator/**` | permitAll (guest) |
| `/api/admin/**` | ADMIN |
| `/api/contributor/**` | CONTRIBUTOR hoặc ADMIN |
| `/api/user/algorithms/**` | USER hoặc CONTRIBUTOR |
| `GET /api/user/role-request` | USER hoặc CONTRIBUTOR |
| `/api/user/graphs/**` | USER, CONTRIBUTOR hoặc ADMIN |
| `/api/user/**` | USER |
| còn lại | authenticated |

Lỗi xác thực/phân quyền trả JSON: `AuthenticationEntryPoint` → 401 `{"error":"Unauthorized"}`, `AccessDeniedHandler` → 403 `{"error":"Forbidden"}` (khớp shape `ErrorResponse` của `GraphController`).

CORS: `app.cors.allowed-origins` (dev: `localhost:3000,5173`; docker compose override cho prod). Env: `JWT_SECRET`, `DB_USERNAME`, `DB_PASSWORD`.

### Vai (Role enum)
`USER`, `CONTRIBUTOR`, `ADMIN` (+ guest ngầm qua public endpoints). Nâng vai qua `RoleUpgradeRequest` do admin duyệt.

---

## 6. Thực thi thuật toán (Algorithm Execution)

Đầu vào thống nhất `AlgorithmExecuteRequest{algorithmId | slug, graphId, sourceVertex, targetVertex, parameters}`. `AlgorithmExecutionDispatcher.execute` routing:

### 6.1 BUILTIN
- Nếu `algorithmId` null → dùng `slug` → `executeBuiltin(slug, request)`.
- Nếu `definition.source == BUILTIN` → `executeBuiltin(definition.builtinServiceName, request)`.
- `switch` trên builtin name → gọi service JGraphT tương ứng:
  `dijkstra | bellman-ford | astar | kruskal | prim | pagerank | maxclique | graphcoloring | louvain | cp-solver | bfs | dfs`.
- Nếu service không trả `steps`, dispatcher tự dựng: `buildStepsFromPath` (START/VISIT/END) hoặc `buildStepsFromEdgeList` (ADD_EDGE, dùng regex parse `"from-to (weight)"`).
- Gán `complexity` theo bảng tĩnh + forward `visualizationType` từ DB.

### 6.2 CONTRIBUTED
- Lấy `definition.sourceCode` (fallback `processingLogic` cho legacy rows).
- `serializeGraph` → JSON: `{vertices:[{id,label}], edges:[{from,to,weight}], source?, target?}` (label dùng làm id — contract sandbox, xem ADR-002 trong code).
- `CodeExecutionService.execute(language, source, input)` → `SandboxExecutionEngine.executeInSandbox`.
- Parse stdout JSON: trích `path` / `edges`/`mst` / `totalWeight` / `statistics` / `steps` (tự khai báo) → dựng `AlgorithmResult`.

Mọi endpoint dedicated (vd `/shortest-path/dijkstra`) gọi service trực tiếp rồi enrich `visualizationType` qua helper `withVisualizationType`.

### Thuật toán dựng sẵn — registry
`BuiltinAlgorithmRegistry` (`@Component`) hard-code metadata 13 thuật toán + **input parameters chuẩn theo category** (SHORTEST_PATH cần source+target; CENTRALITY cần dampingFactor+maxIterations; …). Registry là **single source of truth** cho metadata builtin — không lưu trong DB. Endpoint `GET /api/user/algorithms/available` ghép registry builtins + contributed APPROVED (graceful degradation nếu DB lỗi).
### 6.3 So sánh thuật toán (Algorithm Comparison)

Gói `service/algorithm/comparison/` chạy ≥2 thuật toán **cùng category** (builtin + contributed APPROVED) trên một đồ thị, tổng hợp metric từng thuật toán thành `ComparisonResult`:
- `AlgorithmComparisonService.compare(ComparisonRequest)` — build candidates (slug builtin hoặc `algorithmId` contributed), validate, chạy từng thuật toán qua `AlgorithmExecutionDispatcher`, trích metric qua `ComparisonMetricExtractor`, đóng gói `ComparisonResult`.
- `ComparisonRequestValidator` — **fail-fast** trước khi chạy: sai category, <2 candidates, vượt cap số lượng, vượt projected tổng timeout, đồ thị không tương thích → trả lỗi ngay.
- Thất bại từng thuật toán được **cách ly**: một run lỗi không abort các run khác.
- Endpoint: `POST /api/user/algorithms/compare` (`@PreAuthorize` USER hoặc CONTRIBUTOR); riêng `POST /api/user/algorithms/shortest-path/compare` và `/mst/compare` so sánh nhanh 2 category đó.
- DTO: `ComparisonRequest`, `ComparisonResult`, `ComparisonCandidate`, `ComparisonEntry`, `BetterIs`. Frontend: trang `AlgorithmCompare` (`/user/compare`) trong `UserLayout`.

---

## 7. Sandbox cô lập (Code Execution Isolation)

`SandboxExecutionEngine.executeInSandbox(sourceCode, language, input)`:

1. Base64-encode source + input.
2. Xây lệnh `sh`: giải mã source → `/tmp/Solution.{java,py,cpp}`, giải mã input → `/tmp/input.txt`, rồi:
   - **Java**: `javac -d /tmp Solution.java && java -cp /tmp Solution`
   - **Python**: `python /tmp/solution.py`
   - **C++**: `g++ -O2 -o /tmp/solution solution.cpp && /tmp/solution`
   - stdin redirect nếu có input.
3. `docker run --rm --memory 256m --cpus 1 --network none --pids-limit 128 --entrypoint sh <image> -c <cmd>`.
4. `waitFor(timeoutSeconds=30)`; nếu timeout → `destroyForcibly` + trả `timedOut`.
5. Đọc stdout/stderr → `SandboxResult{output, error, executionTimeMs, success}`.

**Cách ly**: `network=none` (không internet), mem 256m, 1 CPU, 128 PID, timeout 30s, `--rm` (không lưu container). Image `graph-sandbox-{java,python,cpp}:latest` build từ `docker/sandbox/Dockerfile.*` qua `docker compose --profile sandbox build`, `network_mode: none`. Backend mount `/var/run/docker.sock` để spawn chúng. Thư mục `sandbox-tmp` bind-mount để host daemon thấy source files.

`CodeExecutionService` thêm precheck: `docker info` available? image exists? Nếu không → trả kết quả thất bại có thông điệp rõ (không crash).

Dùng chung cho: chạy thuật toán contributed của user + `runTests` của contributor/admin.

---

## 8. Kiến trúc Frontend

### Stack
React 18 + Vite 5, Tailwind CSS (design system dựa trên semantic tokens), Zustand (state), Axios (HTTP), React Router 6. Alias `@` → `frontend/src`.

### Design system & theming
- **Semantic tokens** — CSS variables trong `frontend/src/index.css`, map qua `frontend/tailwind.config.js`: `night` / `night-surface` / `night-elevated` (nền), `accent` / `accent-teal` (nhấn), `ink` / `ink-soft` / `ink-muted` (chữ), `edge` (viền), `success` / `danger` / `warning` (trạng thái), `admin` (vai admin). Mọi màu giao diện đi qua token — không hardcode hex hay Tailwind default palette (`slate`/`indigo`/`purple`…).
- **Shared component classes** (`@layer components` trong `index.css`): `.card`, `.panel`, `.btn-primary/secondary/danger/ghost`, `.input-field`, `.label`, `.field-error`, `.badge` + `.badge-{user,contributor,admin,success,danger,warning,neutral}`; UI kit nhỏ trong `components/ui/` (`Button`, `Input`, `Checkbox`).
- **Light/Dark** — mặc định dark; toggle qua thuộc tính `data-theme` trên `<html>` (`frontend/src/theme.js` + `ThemeToggle`), flip toàn bộ token. Focus ring và `prefers-reduced-motion` xử lý nhất quán.

### Thư viện trực quan
- **Cytoscape** + `react-cytoscapejs` + `cytoscape-dagre` → vẽ đồ thị trong `GraphCanvas`.
- **Monaco Editor** (`@monaco-editor/react`) → soạn thảo code đóng góp.
- **Recharts** → chart kết quả / so sánh.
- **react-hot-toast** → thông báo.
- D3 (dùng cho viz phụ), PrismJS (highlight), lucide-react (icons).

### Cấu trúc trang (theo vai)
- **Public**: `PublicLanding`, `Login`, `Register`, `ForgotPassword`.
| **User** (`pages/User/`): `UserLayout`, `GraphBuilder`, `GraphList`, `GraphViewer`, `GraphHistory`, `AlgorithmCompare` + `ProfilePage`, `ChangeRolePage`, `Notifications`. |
- **Contributor** (`pages/Contributor/`): `AlgorithmEditor` (Monaco), `AlgorithmList`.
- **Admin** (`pages/Admin/`): `AdminLayout`, `Dashboard`, `UserManagement`, `UserDetail`, `AlgorithmApproval`, `AlgorithmReviewDetail`, `RoleRequests`.
- `ProtectedRoute` guard theo role (dựa trên `authStore`).

### State (Zustand)
- `authStore` — user, token, role; persist token.
- `graphStore` — đồ thị hiện tại, vertices/edges.
- `notificationStore` — unread count, list.

### Service
`services/api.js` (Axios instance, interceptor gắn JWT từ authStore, xử lý 401), `services/authService.js`.

### Pattern trực quan thuật toán
`constants/visualizationPatterns.js` chọn pattern theo `visualizationType` từ backend; `PlaybackControlPanel` phát lại `steps[]`; `TestCaseVisualizer` cho test case contributor. `useAlgorithmCompatibility` hook kiểm tra đồ thị có hợp lệ cho thuật toán không.

---

## 9. Deployment (Docker Compose)

`docker-compose.yml` — production-ready, tất cả dữ liệu persist trong MySQL volume:

| Service | Vai trò | Đặc điểm |
|---|---|---|
| `mysql` (mysql:8.0) | DB | volume `mysql-data`, healthcheck `mysqladmin ping` |
| `backend` | API | build từ `Dockerfile`, mount Docker socket + `sandbox-tmp`, healthcheck `/api-docs`, env override (pool, CORS, seed) |
| `frontend` | UI | build từ `frontend/Dockerfile` (nginx port 80), env `API_URL` |
| `sandbox-{java,python,cpp}` | sandbox images | profile `sandbox` — **build riêng** (`docker compose --profile sandbox build`), `network_mode: none`, không thuộc `graph-network` |

Networks: `graph-network` (bridge, frontend↔backend↔mysql) + `code-sandbox` (internal, backend↔sandbox). Sandbox containers thực ra chạy `network=none` nên không cần network bridge.

**Lưu ý quan trọng (AGENTS.md)**: `run.sh`/`run.bat` (gọi `docker-compose up -d --build`) **không build sandbox images**. Cần build riêng trước khi chạy thuật toán đóng góp: `docker compose --profile sandbox build`.

### Chạy local (không Docker)
Cần MySQL 8.0 với DB `graph_db` + user `graphuser`/`graphpass` (URL dùng `createDatabaseIfNotExist=true` nên DB tự tạo). Backend: `mvn spring-boot:run`. Frontend: `npm run dev` (port 3000, proxy `/api`). Sandbox yêu cầu Docker daemon host + 3 images đã build.

---

## 10. Cấu hình (Configuration)

`src/main/resources/application.properties` — các key chính:

| Key | Mặc định | Ý nghĩa |
|---|---|---|
| `server.port` | 8080 | Port backend |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/graph_db?createDatabaseIfNotExist=true...` | DB URL |
| `spring.jpa.hibernate.ddl-auto` | `update` | Tự sinh/migrate schema |
| `app.cors.allowed-origins` | `http://localhost:3000,http://localhost:5173` | CORS dev |
| `app.algorithm.max-vertices` | 10000 | Giới hạn đỉnh |
| `app.algorithm.max-edges` | 50000 | Giới hạn cạnh |
| `app.algorithm.timeout-seconds` | 60 | Timeout thuật toán |
| `app.jwt.secret` | (base64 default, override `JWT_SECRET`) | JWT signing |
| `app.jwt.expiration-ms` | 86400000 (24h) | Token TTL |
| `app.sandbox.timeout-seconds` | 30 | Sandbox timeout |
| `app.sandbox.memory-limit` | 256m | Sandbox mem |
| `app.seed-data.enabled` | false | Seed admin + builtin algorithms (install scripts set true) |
| `springdoc.api-docs.path` / `swagger-ui.path` | `/api-docs` / `/swagger-ui.html` | OpenAPI |
| `management.endpoints.web.exposure.include` | health | Actuator |

Docker compose override: `SPRING_DATASOURCE_*`, `SPRING_JPA_*`, `SPRING_DATASOURCE_HIKARI_*` (max 10/min 5), `APP_CORS_ALLOWED_ORIGINS`, `APP_SEED_DATA_ENABLED`.

---

## 11. Quyết định kiến trúc & Tradeoff (Key Decisions)

| Quyết định | Lý do | Tradeoff |
|---|---|---|
| **`ddl-auto=update`**, không Flyway | Phát triển nhanh, schema theo entity | Không rollback; rủi ro khi entity thay đổi trên DB có dữ liệu |
| **EAGER fetch** `Graph.vertices`/`edges` | Code đơn giản, luôn sẵn đồ thị đầy đủ khi chạy thuật toán | Đồ thị lớn nạp toàn bộ RAM — cần giới hạn `max-vertices/edges` |
| **Builtin metadata hard-code** (`BuiltinAlgorithmRegistry`) thay vì DB | Builtin luôn khả dụng kể cả DB rỗng; giảm phụ thuộc | Thêm builtin cần sửa code + rebuild |
| **Sandbox qua Docker socket** (không phải API runner riêng) | Đơn giản, tận dụng isolation Docker có sẵn | Backend cần quyền truy cập Docker daemon host (khó chạy trên managed PaaS) |
| **JWT stateless** | Scale dễ, không session server-side | Không revoke tức thì (cần blacklist nếu muốn) |
| **Label làm vertex id** trong sandbox contract | Đơn giản hóa đầu vào mã người dùng (xem ADR-002) | Trùng label gây xung đột — contributor phải dùng label duy nhất |
| **JSON stdout contract** cho contributed algorithm | Frontend phát lại steps thống nhất với builtin | Contributor phải xuất đúng JSON schema; không tuân thủ → steps rỗng |
| **Service interface+impl không nhất quán** | Lịch sử; match theo module khi sửa | Hơi khó nhận biết class nào có interface |

---

## 12. Test & Kiểm thử

Test hiện có (xác minh qua `src/test/`):
- `AlgorithmServiceImplTest`, `AlgorithmContributionServiceImplTest` — service logic.
- `AlgorithmExecutionDispatcherTest` — routing builtin/contributed + parsing stdout.
- `CodeExecutionServiceTest` — sandbox precheck (docker available, image exists).
- `GraphGeneratorTest` — sinh đồ thị.
- `GraphappApplicationTests` — Spring context-load smoke test (cần DB/config reachable).
- `AlgorithmControllerTest`, `AlgorithmCompareIntegrationTest` — controller + compare flow E2E.
- `AlgorithmComparisonServiceTest`, `ComparisonMetricExtractorTest`, `ComparisonRequestValidatorTest`, `QualityMetricDescriptorTest` — comparison logic (gói `service/algorithm/comparison/`).
- `GraphControllerRoleAccessTest` — phân quyền endpoint đồ thị (USER/CONTRIBUTOR/ADMIN).
- `SecurityConfigTest` — SecurityFilterChain matchers + JSON 401/403 handlers.

Frontend: `@playwright/test` trong deps (E2E). `npm run lint` ESLint `--max-warnings 0`.

---

## 13. Rủi ro kiến trúc đã biết

1. **`ddl-auto=update` ở prod** — nên chuyển `validate` + Flyway khi có dữ liệu thật.
2. **EAGER fetch** — cân nhắc `@EntityGraph`/DTO projection cho đồ thị lớn.
3. **Docker socket mount** — backend có quyền root tương đương trên host; cần giới hạn ở môi trường shared.
4. **Sandbox command xây bằng string concat** — base64 code an toàn (không shell-escape trực tiếp), nhưng cần rà lại nếu thay entrypoint.
5. **README cũ lỗi thời** — luôn tham chiếu mã nguồn, không tin README khi mơ hồ.
