# Plan: docs-prd-architecture

- **slug:** docs-prd-architecture
- **intent:** clear
- **review_required:** false
- **status:** awaiting-approval (content complete; user explicitly requested these files)
- **deliverable:** two new files under `docs/` — `docs/PRD.md` and `docs/ARCHITECTURE.md` — written verbatim from the fenced blocks below.
- **scope note:** These are documentation deliverables, not product-code changes. The content below is final; the worker's only job is to create the two files with this exact content.

## Context

User asked for a PRD and an architecture document for the Graph Algorithm System project, saved to `docs/`, following `CLAUDE.md`. The content below was derived from reading the actual source (controllers, services, models, `application.properties`, `pom.xml`, `docker-compose.yml`, `frontend/package.json`, frontend page list) — not from the stale README. Written in Vietnamese with English technical terms to match the README's style.

## How to execute (worker)

Create exactly two files. For each, copy everything between the corresponding `<!-- BEGIN FILE: ... -->` and `<!-- END FILE: ... -->` markers **verbatim** (do not include the marker lines themselves, do not reformat, do not translate). If either file already exists, overwrite it.

After creating both files, run the final-verification checks.

## Deliverable 1 — docs/PRD.md

<!-- BEGIN FILE: docs/PRD.md -->
# PRD — Graph Algorithm System

> Product Requirements Document cho hệ thống quản lý và xử lý đồ thị.
> Nguồn sự thật: mã nguồn thực tế (xác minh qua `src/`, `frontend/`, `pom.xml`,
> `docker-compose.yml`, `application.properties`). README.md cũ một phần đã lỗi thời
> (xem AGENTS.md) — tài liệu này ưu tiên mã nguồn.

---

## 1. Mục đích sản phẩm (Product Vision)

Graph Algorithm System là ứng dụng web cho phép sinh ra, quản lý, và thực thi
các thuật toán đồ thị — bao gồm cả thuật toán dựng sẵn (Dijkstra, Kruskal,
PageRank, Bron-Kerbosch, tô màu đồ thị, phát hiện cộng đồng Louvain, BFS/DFS…)
và **thuật toán do người dùng đóng góp** (Java/Python/C++), chạy trong sandbox
Docker cô lập. Ứng dụng đồng thời là **nền tảng học thuật / giảng dạy**: mỗi lần
chạy trả về các bước từng bước (step-by-step) để dựng lại trực quan trên frontend.

**Mục tiêu cốt lõi:**
- Là công cụ chạy + so sánh thuật toán đồ thị với giới hạn thực tế (≤ 10.000 đỉnh, ≤ 50.000 cạnh, timeout 60s).
- Là sân chơi cho contributor đóng góp thuật toán mới qua code, được admin review trước khi áp dụng chung.
- Cách ly an toàn mã người dùng (sandbox Docker, không network, giới hạn CPU/RAM/PID/timeout).
- Cung cấp trực quan hóa (Cytoscape) + phát lại từng bước thuật toán.

---

## 2. Vấn đề & Giải pháp

| Vấn đề | Giải pháp |
|---|---|
| Sinh viên/nghiên cứu cần chạy nhiều thuật toán trên cùng đồ thị để so sánh | Endpoint `compare` cho Shortest Path / MST, trả kèm thời gian + thuật toán nhanh nhất |
| Thuật toán đồ thị phức tạp có nhiều biến thể, không thể hard-code hết toàn bộ | Hệ thống đóng góp: contributor nộp source code Java/Python/C++, chạy test, admin review |
| Mã người dùng chạy trên server là rủi ro bảo mật | Sandbox Docker per-language, `network=none`, mem 256m, cpu 1, pids 128, timeout 30s |
| Cần hiểu "thuật toán làm gì" chứ không chỉ kết quả | `AlgorithmResult.steps[]` — các bước START/VISIT/END/ADD_EDGE để frontend phát lại |
| Đồ thị cần nhập/xuất đa định dạng | Import JSON/CSV (edge list, matrix); Export JSON/CSV matrix/edge list |

---

## 3. Stakeholders / Personas

Bốn vai người dùng (xác nhận qua `Role` enum + `SecurityConfig`):

| Vai | Quyền truy cập | Nguồn sự thật |
|---|---|---|
| **Guest** (khách) | Xem trang public, đăng nhập/đăng ký | `/api/public/**`, `/api/auth/**` permitAll |
| **User** | Quản lý đồ thị của mình, chạy mọi thuật toán (builtin + contributed APPROVED), xem lịch sử, xin lên Contributor | `/api/user/**` hasRole USER |
| **Contributor** | Mọi quyền User + nộp/chỉnh sửa/xóa thuật toán đóng góp, chạy test sandbox | `/api/contributor/**` hasAnyRole CONTRIBUTOR, ADMIN |
| **Admin** | Mọi quyền + duyệt thuật toán đóng góp, quản lý user, dashboard thống kê, xử lý role-upgrade request | `/api/admin/**` hasRole ADMIN |

Luồng nâng vai: User gửi role-upgrade request → Admin duyệt → User thành Contributor.

---

## 4. Yêu cầu chức năng (Functional Requirements)

### 4.1 Quản lý đồ thị (Graph Management)
- **Sinh đồ thị ngẫu nhiên**: cấu hình số đỉnh, số cạnh, có trọng số hay không, trọng số min/max, connected.
- **Tạo đồ thị thủ công**: editor UI + JSON editor.
- **CRUD đầy đủ**: tạo / đọc danh sách / đọc chi tiết / cập nhật / xóa.
- **Import**: JSON, CSV (edge list, matrix).
- **Export**: JSON, CSV matrix, CSV edge list.
- Đồ thị thuộc về user (`Graph.userId`) — cô lập dữ liệu per-user.

### 4.2 Thư viện thuật toán dựng sẵn (Built-in)
13 thuật toán dựng sẵn (nguồn: `BuiltinAlgorithmRegistry`), theo category:

| Category | Thuật toán |
|---|---|
| SHORTEST_PATH | Dijkstra, Bellman-Ford, A* (+ compare) |
| MINIMUM_SPANNING_TREE | Kruskal, Prim (+ compare) |
| TRAVERSAL | BFS, DFS |
| CENTRALITY | PageRank (+ top-N quan trọng) |
| CLIQUE | Max Clique (Bron-Kerbosch), All Maximal Cliques |
| GRAPH_COLORING | M-coloring (backtracking) / greedy + chromatic number |
| COMMUNITY_DETECTION | Louvain (modularity) |
| CONSTRAINT_PROGRAMMING | CP Solver |
| CONSTRAINED_CLUSTERING | CC++ (Union-Find với MUST-LINK / CANNOT-LINK) |

Metadata (slug, category, complexity, input parameters) hard-code trong
`BuiltinAlgorithmRegistry` — **không phụ thuộc DB**, luôn khả dụng kể cả khi DB rỗng.

### 4.3 Thực thi thuật toán (Algorithm Execution)
Hai đường thực thi qua `AlgorithmExecutionDispatcher`:
- **BUILTIN**: gọi trực tiếp service JGraphT tương ứng, trả `AlgorithmResult` + `steps` + `complexity` + `visualizationType`.
- **CONTRIBUTED**: serialize đồ thị → JSON stdin → chạy mã đóng góp trong sandbox → parse stdout JSON → dựng `steps` (path → START/VISIT/END; edges/mst → ADD_EDGE; hoặc steps tự khai báo).

Endpoint thống nhất: `POST /api/user/algorithms/execute` (USER + CONTRIBUTOR).

Mọi kết quả mang `visualizationType` để frontend chọn pattern hiển thị.

### 4.4 Đóng góp & Review thuật toán (Contribution Workflow)
Vòng đời (enum `ApprovalStatus`): `DRAFT → PENDING → APPROVED | REJECTED`.
- Contributor: nộp (`submit`), lưu draft, sửa, xóa, xem chi tiết, xem danh sách "của tôi".
- Contributor: `run-tests` — chạy mã trên các test case qua sandbox, trả kết quả từng case.
- Admin: review, approve/reject kèm feedback, gán quality rating.
- Thuật toán APPROVED mới xuất hiện trong `GET /api/user/algorithms/available` (ghép với built-in).
- Khi nộp mới → tạo notification cho role ADMIN.

### 4.5 Sandbox thực thi mã (Code Execution)
- Ba ngôn ngữ: Java, Python, C++ (`Language` enum).
- Image Docker per-language: `graph-sandbox-{java,python,cpp}:latest`.
- Cách ly: `--network none`, `--memory 256m`, `--cpus 1`, `--pids-limit 128`, `--rm`, timeout 30s.
- Mã nguồn base64-encode → ghi vào file → compile (javac/g++)/interpret (python) → chạy với stdin.
- Dùng chung cho: (a) chạy thuật toán đóng góp của user, (b) chạy test case khi contributor/admin test.
- Yêu cầu host Docker daemon (mount `/var/run/docker.sock`) + image đã build (`docker compose --profile sandbox build`).

### 4.6 Xác thực & Phân quyền (Auth)
- JWT stateless (`SessionCreationPolicy.STATELESS`), filter `JwtAuthenticationFilter` trước `UsernamePasswordAuthenticationFilter`.
- BCrypt cho mật khẩu.
- `POST /api/auth/login`, `POST /api/auth/register`, `GET /api/auth/me`, đổi mật khẩu.
- JWT secret + expiration cấu hình qua `app.jwt.*` (env `JWT_SECRET`).
- Phân quyền theo URL pattern (xem `SecurityConfig`): public, admin, contributor, user.

### 4.7 Quản trị (Admin)
- `AdminDashboardController`: thống kê (số user, số thuật toán, số đóng góp chờ duyệt, v.v.).
- Quản lý user: xem, khóa/mở, đổi role.
- Duyệt thuật toán đóng góp (approve/reject + feedback + rating).
- Xử lý role-upgrade request.

### 4.8 Thông báo (Notifications)
- `NotificationController` + `NotificationService`.
- Notification theo user cá nhân hoặc theo role (ví dụ: thông báo cho tất cả admin khi có đóng góp mới).
- Bell icon trên header + trang Notifications dedications.

### 4.9 Hồ sơ người dùng (Profile)
- `UserProfileController`: cập nhật displayName, đổi mật khẩu, xem hoạt động của tôi.
- `ActivityLog`: ghi các action (USER_LOGIN, USER_REGISTER, …) — base cho dashboard + audit.

---

## 5. Yêu cầu phi chức năng (Non-Functional)

| Khía cạnh | Yêu cầu | Nguồn cấu hình |
|---|---|---|
| Hiệu năng | Đồ thị ≤ 10.000 đỉnh / ≤ 50.000 cạnh; thuật toán timeout 60s | `app.algorithm.max-vertices/edges/timeout-seconds` |
| Bảo mật mã người dùng | Sandbox cô lập mạng, giới hạn tài nguyên, timeout 30s, mem 256m | `app.sandbox.*` + `SandboxExecutionEngine` |
| Khả dụng | Backend healthcheck `/api-docs`; restart `unless-stopped` | `docker-compose.yml` |
| Mở rộng | Stateless JWT, pool Hikari (max 10/min 5) | `SecurityConfig`, compose env |
| API docs | Swagger UI tại `/swagger-ui.html`, OpenAPI tại `/api-docs` | `springdoc.*` |
| Đa ngôn ngữ UI | Tiếng Việt (mô tả bước thuật toán bằng tiếng Việt) | `AlgorithmExecutionDispatcher` |
| Cô lập dữ liệu | Đồ thị gắn `userId`; chỉ chủ sở hữu mới truy cập | `Graph.userId` + service layer |

---

## 6. Giới hạn phạm vi (Scope)

### Trong phạm vi
- Ứng dụng đơn (backend + frontend), deploy qua Docker Compose.
- Thuật toán đồ thị tĩnh (không stream real-time, không collaborative editing).
- Một instance backend (không horizontally-scaled session state — JWT stateless cho phép scale nhưng cấu hình hiện tại đơn instance).

### Ngoài phạm vi (Must-NOT-Have)
- Không có real-time collaboration nhiều người trên cùng đồ thị.
- Không có Redis / cache layer ngoài bộ nhớ tiến trình.
- Không có rate limiting (đề cập trong README cũ nhưng chưa triển khai).
- Không có migration tool (Flyway/Liquibase) — schema tự sinh qua `ddl-auto=update`.
- Không export đồ thị ra PNG/PDF (chỉ JSON/CSV).

---

## 7. Metric thành công (Success Metrics)

- Mọi thuật toán builtin chạy đúng trên đồ thị mẫu, trả `steps` không rỗng.
- Contributor nộp thuật toán → chạy test sandbox → pass → admin approve → xuất hiện trong `available` cho mọi user.
- Sandbox chặn mã độc: không truy cập mạng, không vượt mem/CPU/timeout.
- User chỉ thấy/sửa đồ thị thuộc sở hữu của mình.
- Đồ thị 100 đỉnh phản hồi < 2s (mục tiêu README).

---

## 8. Rủi ro & Lưu ý đã biết

- **`ddl-auto=update`** trong môi trường có dữ liệu — schema tự thay đổi, không có rollback. Cẩn trọng khi thay entity.
- **EAGER fetch** trên `Graph.vertices` / `Graph.edges` — đồ thị lớn sẽ nạp toàn bộ vào RAM.
- **README cũ lỗi thời** (entry point sai, thiếu controller/service) — luôn tham chiếu mã nguồn.
- **Sandbox phụ thuộc Docker host** — không chạy được trên môi trường không có Docker daemon (một số CI/managed platform).
<!-- END FILE: docs/PRD.md -->

## Deliverable 2 — docs/ARCHITECTURE.md

<!-- BEGIN FILE: docs/ARCHITECTURE.md -->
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
│  Pages (Login, GraphBuilder, GraphViewer, AlgorithmLibrary,          │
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
| `service/algorithm` | thuật toán JGraphT | `ShortestPathService`, `MSTService`, `MaxCliqueService`, `PageRankService`, `GraphColoringService(+Impl)`, `LouvainCommunityService(+Impl)`, `TraversalService`, `CPSolverService`, `ConstrainedClusteringService`, `ClusteringService`, `CcPlusPlusAlgorithm` |
| `service/execution` | sandbox + dispatch | `AlgorithmExecutionDispatcher`, `CodeExecutionService`, `SandboxExecutionEngine`, `TestCaseRunner`, `SandboxResult` |
| `repository` | 9 JPA repositories | Data access (Hikari pool) |
| `model` | 20 entity/enum | `Graph`, `Vertex`, `Edge`, `User`, `Role`, `AlgorithmDefinition`, `AlgorithmExecution`, `TestCase`, `InputParameter`, `RoleUpgradeRequest`, `ActivityLog`, `Notification`, `Language`, `GraphType`, `GraphModelType`, `VisualizationType`, `ApprovalStatus`, `UpgradeStatus`, `UserStatus`, `ActivityAction`, `AlgorithmSource` |
| `dto` | request/response DTOs | `AlgorithmRequest`, `AlgorithmResult`, `AlgorithmStep`, `AuthRequest/Response`, `GraphDTO`, `CodeExecutionResult`, `ComparisonResult`, … (Lombok `@Builder`) |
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
| `/api/auth/**`, `/api/public/**`, `/swagger-ui/**`, `/api-docs/**`, `/actuator/**` | permitAll (guest) |
| `/api/admin/**` | ADMIN |
| `/api/contributor/**` | CONTRIBUTOR hoặc ADMIN |
| `/api/user/algorithms/**` | USER hoặc CONTRIBUTOR |
| `GET /api/user/role-request` | USER hoặc CONTRIBUTOR |
| `/api/user/**` | USER |
| còn lại | authenticated |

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
React 18 + Vite 5, Tailwind CSS (config dark design system với token `night`/`accent`/`ink`), Zustand (state), Axios (HTTP), React Router 6. Alias `@` → `frontend/src`.

### Thư viện trực quan
- **Cytoscape** + `react-cytoscapejs` + `cytoscape-dagre` → vẽ đồ thị trong `GraphCanvas`.
- **Monaco Editor** (`@monaco-editor/react`) → soạn thảo code đóng góp.
- **Recharts** → chart kết quả / so sánh.
- **react-hot-toast** → thông báo.
- D3 (dùng cho viz phụ), PrismJS (highlight), lucide-react (icons).

### Cấu trúc trang (theo vai)
- **Public**: `PublicLanding`, `Login`, `Register`, `ForgotPassword`.
- **User** (`pages/User/`): `UserLayout`, `GraphBuilder`, `GraphList`, `GraphViewer`, `GraphHistory` + `ProfilePage`, `ChangeRolePage`, `Notifications`, `AlgorithmLibrary`.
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

Frontend: `@playwright/test` trong deps (E2E). `npm run lint` ESLint `--max-warnings 0`.

---

## 13. Rủi ro kiến trúc đã biết

1. **`ddl-auto=update` ở prod** — nên chuyển `validate` + Flyway khi có dữ liệu thật.
2. **EAGER fetch** — cân nhắc `@EntityGraph`/DTO projection cho đồ thị lớn.
3. **Docker socket mount** — backend có quyền root tương đương trên host; cần giới hạn ở môi trường shared.
4. **Sandbox command xây bằng string concat** — base64 code an toàn (không shell-escape trực tiếp), nhưng cần rà lại nếu thay entrypoint.
5. **README cũ lỗi thời** — luôn tham chiếu mã nguồn, không tin README khi mơ hồ.
<!-- END FILE: docs/ARCHITECTURE.md -->

## Todos

- [ ] 1. Create `docs/PRD.md` with the exact content between `<!-- BEGIN FILE: docs/PRD.md -->` and `<!-- END FILE: docs/PRD.md -->` markers above (overwrite if exists).
- [ ] 2. Create `docs/ARCHITECTURE.md` with the exact content between `<!-- BEGIN FILE: docs/ARCHITECTURE.md -->` and `<!-- END FILE: docs/ARCHITECTURE.md -->` markers above (overwrite if exists).

## Final verification wave

- [ ] F1. `docs/PRD.md` exists and starts with `# PRD — Graph Algorithm System` and contains section `## 1. Mục đích sản phẩm`.
- [ ] F2. `docs/ARCHITECTURE.md` exists and starts with `# Kiến trúc — Graph Algorithm System` and contains section `## 6. Thực thi thuật toán`.
- [ ] F3. Both files contain NO marker lines (`<!-- BEGIN FILE` / `<!-- END FILE`) — markers were extraction boundaries only, not file content.
- [ ] F4. Run `git status` — only two new untracked files under `docs/`; no source code changed.

## Notes

- Content sourced from actual code (controllers, services, models, `application.properties`, `pom.xml`, `docker-compose.yml`, `frontend/package.json`, frontend page glob) — not the stale README. Entry point confirmed as `GraphappApplication`.
- Written in Vietnamese with English technical terms to match README.md style and the user's language.
- No product code touched; documentation-only deliverable. Follows CLAUDE.md (think before coding — explored first; simplicity — no over-engineering; surgical — only the two requested files).
