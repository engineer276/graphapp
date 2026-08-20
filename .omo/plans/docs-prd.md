# Plan: docs-prd

- **slug:** docs-prd
- **intent:** clear
- **review_required:** false
- **status:** awaiting-approval (content complete; user explicitly requested this file)
- **deliverable:** one new file `docs/PRD.md`, written verbatim from the fenced block below.
- **scope note:** Documentation deliverable only — no product-code change. Content is final; worker's only job is to create the file with this exact content.

## Context

User asked for a PRD for the Graph Algorithm System project, saved to `docs/`, following `CLAUDE.md`. Content derived from reading actual source (controllers, services, models, `application.properties`, `pom.xml`, `docker-compose.yml`, `frontend/package.json`, frontend page list) — not the stale README. Written in Vietnamese with English technical terms to match README style.

## How to execute (worker)

Create exactly one file. Copy everything between `<!-- BEGIN FILE: docs/PRD.md -->` and `<!-- END FILE: docs/PRD.md -->` **verbatim** (do not include the marker lines, do not reformat, do not translate). If the file already exists, overwrite it. Then run the final-verification checks.

## Deliverable — docs/PRD.md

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

## Todos

- [ ] 1. Create `docs/PRD.md` with the exact content between `<!-- BEGIN FILE: docs/PRD.md -->` and `<!-- END FILE: docs/PRD.md -->` markers above (overwrite if exists).

## Final verification wave

- [ ] F1. `docs/PRD.md` exists and starts with `# PRD — Graph Algorithm System` and contains section `## 1. Mục đích sản phẩm`.
- [ ] F2. File contains NO marker lines (`<!-- BEGIN FILE` / `<!-- END FILE`) — markers were extraction boundaries only, not file content.
- [ ] F3. Run `git status` — only `docs/PRD.md` is a new untracked file; no source code changed.
