# PRD — Graph Algorithm Platform

**Phiên bản:** 1.0  
**Ngày:** 2026-08-10  
**Phạm vi:** Tài liệu yêu cầu sản phẩm dùng để tạo các biểu đồ nghiệp vụ (Use Case, Activity, Sequence, ERD)

---

## 1. Tổng quan sản phẩm

### 1.1 Mô tả

**Graph Algorithm Platform** là nền tảng web cho phép người dùng xây dựng đồ thị, chạy các thuật toán đồ thị cổ điển và thuật toán do cộng đồng đóng góp, đồng thời trực quan hóa kết quả theo thời gian thực.

### 1.2 Mục tiêu sản phẩm

| # | Mục tiêu | Chỉ số thành công |
|---|----------|-------------------|
| 1 | Cho phép người dùng tạo và quản lý đồ thị | Tạo đồ thị ≤ 10.000 đỉnh, 50.000 cạnh |
| 2 | Chạy thuật toán đồ thị nhanh, an toàn | Thực thi ≤ 60s (builtin), ≤ 30s (sandbox) |
| 3 | Cho phép cộng đồng đóng góp thuật toán | Luồng submit → review → approve hoàn chỉnh |
| 4 | Quản trị viên kiểm soát toàn bộ nền tảng | Quản lý user, duyệt thuật toán, xem thống kê |

### 1.3 Tech Stack

- **Frontend:** React 18 + Vite, TailwindCSS, Cytoscape.js, Monaco Editor
- **Backend:** Spring Boot 3.2 / Java 17, JGraphT, JWT Auth
- **Database:** MySQL 8.0 (JPA auto-DDL, không dùng migration)
- **Sandbox:** Docker container (Java / Python / C++) với memory limit 256 MB

---

## 2. Actors (Tác nhân)

| Actor | Mô tả | Quyền hạn | Điều kiện |
|-------|-------|-----------|-----------|
| **Guest** | Khách chưa đăng nhập | Xem trang giới thiệu | Không cần tài khoản |
| **User** | Người dùng đã đăng ký | Quản lý đồ thị, chạy thuật toán, xem thông báo | role = USER |
| **Contributor** | Người dùng nâng cấp | Tất cả quyền User + đóng góp thuật toán mới | role = CONTRIBUTOR |
| **Admin** | Quản trị viên hệ thống | Toàn bộ quyền + quản lý user, duyệt thuật toán | role = ADMIN |

> **Phân quyền:** CONTRIBUTOR kế thừa toàn bộ quyền USER. Nâng role cần Admin duyệt.

---

## 3. Use Cases theo nhóm

### UC-01 · Xác thực & Tài khoản

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-01-1 | Đăng ký tài khoản | Guest | Nhập email, username, password → tạo tài khoản role=USER |
| UC-01-2 | Đăng nhập | Guest | Nhập credentials → nhận JWT token |
| UC-01-3 | Xem thông tin cá nhân | User | GET /api/auth/me → trả về UserDTO |
| UC-01-4 | Cập nhật profile | User | Sửa displayName và thông tin cá nhân |
| UC-01-5 | Đổi mật khẩu | User | Nhập mật khẩu cũ và mới để cập nhật |
| UC-01-6 | Đăng xuất | User | Xóa JWT token phía client |

---

### UC-02 · Quản lý Đồ thị

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-02-1 | Sinh đồ thị ngẫu nhiên | User | Nhập số đỉnh, số cạnh, loại đồ thị → tạo và lưu |
| UC-02-2 | Preview đồ thị (không lưu) | User | Sinh đồ thị tạm để xem trước, không lưu DB |
| UC-02-3 | Tạo đồ thị thủ công | User | Vẽ đỉnh và cạnh trên canvas → lưu |
| UC-02-4 | Xem danh sách đồ thị | User | Lấy tất cả đồ thị đã tạo, sắp xếp theo ngày |
| UC-02-5 | Xem chi tiết đồ thị | User | Lấy đồ thị kèm toàn bộ đỉnh và cạnh |
| UC-02-6 | Cập nhật đồ thị | User | Sửa đỉnh, cạnh của đồ thị đã tồn tại |
| UC-02-7 | Xóa đồ thị | User | Xóa đồ thị và tất cả dữ liệu liên quan |
| UC-02-8 | Import từ JSON | User | Parse và lưu đồ thị từ file JSON |
| UC-02-9 | Import từ CSV Matrix | User | Parse ma trận kề CSV → lưu đồ thị |
| UC-02-10 | Import từ CSV Edge List | User | Parse danh sách cạnh CSV → lưu đồ thị |
| UC-02-11 | Export sang JSON | User | Tải file JSON của đồ thị về máy |
| UC-02-12 | Export sang CSV Matrix | User | Tải file ma trận kề CSV |
| UC-02-13 | Export sang CSV Edge List | User | Tải file danh sách cạnh CSV |
| UC-02-14 | Xem lịch sử thực thi | User | Xem các lần chạy thuật toán trên đồ thị |

---

### UC-03 · Thực thi Thuật toán

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-03-1 | Xem danh sách thuật toán | User | Builtin + tất cả APPROVED contributed |
| UC-03-2 | Chạy Dijkstra | User | Tìm đường đi ngắn nhất từ source → target |
| UC-03-3 | Chạy Bellman-Ford | User | Tìm đường đi ngắn nhất, xử lý cạnh âm |
| UC-03-4 | Chạy A* | User | Tìm đường đi với heuristic |
| UC-03-5 | So sánh Shortest Path | User | Chạy đồng thời 3 giải thuật, so sánh thời gian |
| UC-03-6 | Chạy Kruskal MST | User | Tìm cây khung nhỏ nhất (Kruskal) |
| UC-03-7 | Chạy Prim MST | User | Tìm cây khung nhỏ nhất (Prim) |
| UC-03-8 | So sánh MST | User | Chạy đồng thời Kruskal + Prim, so sánh |
| UC-03-9 | Chạy BFS | User | Duyệt đồ thị theo chiều rộng |
| UC-03-10 | Chạy DFS | User | Duyệt đồ thị theo chiều sâu |
| UC-03-11 | Chạy Max Clique | User | Tìm clique lớn nhất (Bron-Kerbosch) |
| UC-03-12 | Chạy All Maximal Cliques | User | Tìm tất cả clique tối đại |
| UC-03-13 | Chạy PageRank | User | Tính điểm quan trọng của mỗi đỉnh |
| UC-03-14 | Tìm Top-N Vertices | User | Lấy N đỉnh có PageRank cao nhất |
| UC-03-15 | Chạy Graph Coloring | User | Tô màu đồ thị (greedy hoặc M-coloring) |
| UC-03-16 | Chạy Louvain Community | User | Phát hiện cộng đồng trong đồ thị |
| UC-03-17 | Thực thi Contributed Algorithm | User | Chạy thuật toán cộng đồng trong Docker sandbox |
| UC-03-18 | Xem kết quả Visualization | User | Cytoscape tô màu path/MST/community |

---

### UC-04 · Đóng góp Thuật toán (Contributor)

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-04-1 | Xem danh sách thuật toán của mình | Contributor | Tất cả algorithms do mình tạo |
| UC-04-2 | Tạo thuật toán mới | Contributor | Nhập metadata + viết code Java/Python/C++ |
| UC-04-3 | Lưu nháp (DRAFT) | Contributor | Lưu thuật toán ở trạng thái DRAFT |
| UC-04-4 | Chạy test cases trong sandbox | Contributor | Thực thi code với test cases, xem PASS/FAIL |
| UC-04-5 | Nộp thuật toán để duyệt | Contributor | Status → PENDING_REVIEW, thông báo Admin |
| UC-04-6 | Xem chi tiết thuật toán | Contributor | Code, metadata, kết quả test |
| UC-04-7 | Cập nhật thuật toán | Contributor | Sửa code, metadata (khi DRAFT hoặc REJECTED) |
| UC-04-8 | Xóa thuật toán | Contributor | Xóa thuật toán (chỉ khi DRAFT) |

---

### UC-05 · Quản trị hệ thống (Admin)

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-05-1 | Xem Dashboard thống kê | Admin | Số user, đồ thị, lần thực thi, algorithms |
| UC-05-2 | Xem thống kê submissions | Admin | Biểu đồ số thuật toán nộp theo thời gian |
| UC-05-3 | Xem danh sách user | Admin | Tìm kiếm, lọc theo role/status, phân trang |
| UC-05-4 | Xem chi tiết user | Admin | Thông tin đầy đủ của từng user |
| UC-05-5 | Thay đổi role user | Admin | USER ↔ CONTRIBUTOR ↔ ADMIN |
| UC-05-6 | Thay đổi status user | Admin | ACTIVE / SUSPENDED / BANNED |
| UC-05-7 | Xóa user | Admin | Xóa đơn lẻ hoặc hàng loạt |
| UC-05-8 | Xem yêu cầu nâng role | Admin | Danh sách RoleUpgradeRequest pending |
| UC-05-9 | Duyệt yêu cầu nâng role | Admin | Chấp thuận → User.role = CONTRIBUTOR |
| UC-05-10 | Từ chối yêu cầu nâng role | Admin | Từ chối kèm lý do |
| UC-05-11 | Xem thuật toán chờ duyệt | Admin | Lọc status = PENDING_REVIEW |
| UC-05-12 | Xem chi tiết thuật toán cần review | Admin | Code, metadata, test cases đầy đủ |
| UC-05-13 | Chạy test tự động | Admin | Run tất cả test cases của thuật toán |
| UC-05-14 | Phê duyệt thuật toán | Admin | status = APPROVED + quality rating + feedback |
| UC-05-15 | Từ chối thuật toán | Admin | status = REJECTED + feedback giải thích |

---

### UC-06 · Nâng Role & Thông báo

| ID | Use Case | Actor | Mô tả |
|----|----------|-------|-------|
| UC-06-1 | Gửi yêu cầu nâng role | User | Upload CV PDF + lý do → RoleUpgradeRequest |
| UC-06-2 | Tải lên CV | User | Upload file PDF ≤ 5MB |
| UC-06-3 | Xem danh sách thông báo | User | Tất cả notification của mình |
| UC-06-4 | Đánh dấu thông báo đã đọc | User | isRead = true |
| UC-06-5 | Xóa thông báo | User | Xóa notification |

---

## 4. Luồng nghiệp vụ (Business Flows)

### Flow 1 — Xác thực & Phân quyền

```
[Guest] → Truy cập hệ thống
       → Chưa có TK? → Đăng ký (email, username, password)
                     → Validate → Tạo User (role=USER, status=ACTIVE)
                     → Cấp JWT token
       → Có TK? → Đăng nhập (email, password)
               → Xác thực credentials → Cấp JWT token
→ Đính kèm JWT vào header mọi request
→ Phân quyền theo role → Chuyển hướng Dashboard
→ Ghi Activity Log
```

**Lỗi:** Sai credentials → 401 | Email trùng → 400 | Token hết hạn → 403

---

### Flow 2 — Tạo & Quản lý Đồ thị

```
[User] → Vào Graph Management
       → Chọn phương thức tạo:
         (A) Random: nhập [vertices, edges, type]
             → POST /graphs/generate → GraphService → lưu DB
         (B) Thủ công: vẽ đỉnh/cạnh trên canvas
             → POST /graphs/manual → GraphService → lưu DB
         (C) Import: chọn định dạng [JSON | CSV Matrix | CSV EdgeList]
             → POST /graphs/import → parse → lưu DB
       → Trả về GraphDTO → Render trên Cytoscape
→ Danh sách đồ thị → Chọn → [Sửa | Xóa | Export | Chạy thuật toán]
```

**Ràng buộc:** max 10.000 đỉnh, 50.000 cạnh

---

### Flow 3 — Thực thi Thuật toán

```
[User] → Chọn đồ thị → GraphViewer
       → GET /algorithms/available (Builtin + APPROVED contributed)
       → Chọn thuật toán + nhập tham số
       → POST /algorithms/execute
       → AlgorithmExecutionDispatcher phân loại:
         (A) BUILTIN → Service tương ứng → JGraphT thực thi
         (B) CONTRIBUTED → SandboxExecutionEngine
                         → Docker [java|python|cpp]
                         → Timeout 30s / RAM 256MB
       → AlgorithmResult (steps, path, executionTimeMs)
       → Cytoscape render: tô màu path/MST/community
       → Lưu AlgorithmExecution vào DB
```

---

### Flow 4 — Đóng góp Thuật toán

```
[Contributor] → Algorithm Editor (Monaco)
              → Nhập: name, description, category, complexity
              → Viết source code (Java / Python / C++)
              → Thêm test cases
              → Chạy thử: POST /algorithms/{id}/run-tests
                → Docker sandbox → PASS/FAIL per test case
                → (lặp lại đến khi hài lòng)
              → Lưu nháp: POST /algorithms/draft (DRAFT)
              → Nộp duyệt: POST /algorithms (PENDING_REVIEW)
                → NotificationService → Admin nhận thông báo
```

---

### Flow 5 — Duyệt Thuật toán (Admin)

```
[Admin] → Nhận notification "NEW_ALGORITHM_SUBMITTED"
        → GET /admin/approvals?status=PENDING_REVIEW
        → Chọn thuật toán → Xem code, metadata, test cases
        → POST /approvals/{id}/run-tests → Xem kết quả tự động
        → Đánh giá qualityRating (1-5) + ghi reviewFeedback
        → [Approve]: status=APPROVED
                   → Contributor nhận notification "APPROVED"
                   → Thuật toán xuất hiện trong Algorithm Library
        → [Reject]:  status=REJECTED + feedback
                   → Contributor nhận notification "REJECTED"
                   → Contributor sửa và nộp lại được
```

---

### Flow 6 — Nâng Role User → Contributor

```
[User] → Trang "Yêu cầu nâng Role"
       → Điền lý do + upload CV PDF (≤5MB, PDF only)
       → POST /upload-cv → Validate → lưu file với UUID filename
       → POST /upgrade-request → RoleUpgradeRequest (PENDING)
       → NotificationService → Admin nhận "NEW_ROLE_REQUEST"
[Admin] → Xem role-requests → Review CV + lý do
        → [Approve]: User.role = CONTRIBUTOR → Thông báo User
        → [Reject]:  Gửi lý do → User nộp lại được
```

---

### Flow 7 — Quản lý Người dùng (Admin)

```
[Admin] → User Management
        → GET /admin/users [?search=&role=&status=&page=&size=]
        → Chọn user:
          (A) Xem chi tiết: GET /users/{id}
          (B) Đổi Role:    PATCH /users/{id}/role
          (C) Đổi Status:  PATCH /users/{id}/status
          (D) Xóa đơn:     DELETE /users/{id}
          (E) Xóa loạt:    DELETE /users/bulk [ids]
```

---

## 5. Domain Model

```
User {id, email, username, displayName, role, status, createdAt, lastActiveAt}
  └─ role: USER | CONTRIBUTOR | ADMIN
  └─ status: ACTIVE | SUSPENDED | BANNED

Graph {id, name, description, graphType, modelType, createdAt}
  └─ graphType: DIRECTED | UNDIRECTED
  ├─ vertices: List<Vertex>
  └─ edges: List<Edge>

Vertex {id, label, x, y, graphId}
Edge {id, source, target, weight, graphId}

AlgorithmDefinition {id, name, description, category}
  ├─ source: BUILTIN | CONTRIBUTED
  ├─ language: JAVA | PYTHON | CPP
  ├─ sourceCode, testCases (JSON)
  ├─ timeComplexity, spaceComplexity
  ├─ status: DRAFT | PENDING_REVIEW | APPROVED | REJECTED
  ├─ submittedBy (→ User), reviewedBy (→ User)
  └─ reviewFeedback, qualityRating

AlgorithmExecution {id, graphId, algorithmName, result, executionTimeMs, executedBy, executedAt}

Notification {id, recipientId, type, title, message, isRead, referenceId, createdAt}

RoleUpgradeRequest {id, userId, reason, cvFilename, status, reviewedBy, createdAt}
  └─ status: PENDING | APPROVED | REJECTED

ActivityLog {id, userId, action, createdAt}
```

---

## 6. Ràng buộc & Giới hạn hệ thống

| Tham số | Giá trị | Nguồn cấu hình |
|---------|---------|---------------|
| Số đỉnh tối đa / đồ thị | 10.000 | `app.algorithm.max-vertices` |
| Số cạnh tối đa / đồ thị | 50.000 | `app.algorithm.max-edges` |
| Timeout builtin algorithm | 60 giây | `app.algorithm.timeout-seconds` |
| Timeout sandbox (contributed) | 30 giây | `app.sandbox.timeout-seconds` |
| RAM sandbox | 256 MB | `app.sandbox.memory-limit` |
| Kích thước CV upload | ≤ 5 MB | `UploadController` |
| Định dạng CV | PDF only | `UploadController` |
| DB connection pool | max 10 / min idle 5 | Hikari |
| CORS cho phép | localhost:3000, localhost:5173 | `CorsConfig` |

---

## 7. Danh sách Biểu đồ cần tạo

| ID | Loại biểu đồ | Tên gợi ý | Actors liên quan | Ghi chú |
|----|-------------|-----------|-----------------|---------|
| D-01 | **Use Case Diagram** | Tổng quan hệ thống | Guest, User, Contributor, Admin | 1 biểu đồ duy nhất bao toàn bộ |
| D-02 | **Activity Diagram** | Xác thực & Phân quyền | Guest, User | Đăng ký / đăng nhập / JWT / redirect |
| D-03 | **Activity Diagram** | Quản lý Đồ thị | User | Tạo / sửa / xóa / import / export |
| D-04 | **Activity Diagram** | Thực thi Thuật toán | User | Chọn, chạy, sandbox, visualization |
| D-05 | **Activity Diagram** | Đóng góp & Duyệt thuật toán | Contributor, Admin | Submit → Review → Approve/Reject |
| D-06 | **Activity Diagram** | Nâng Role | User, Admin | CV upload → Pending → Approve |
| D-07 | **Sequence Diagram** | Chạy Dijkstra | User ↔ Backend ↔ JGraphT | Chi tiết request/response |
| D-08 | **Sequence Diagram** | Contributed Algorithm Sandbox | Contributor ↔ Backend ↔ Docker | Docker lifecycle |
| D-09 | **Sequence Diagram** | Submit & Review | Contributor ↔ Admin ↔ System | Notification flow |
| D-10 | **ERD / Class Diagram** | Domain Model | — | User, Graph, Algorithm, Execution |

---

## 8. API Reference (dùng khi vẽ Sequence Diagram)

### Auth
| Method | Endpoint | Actor |
|--------|----------|-------|
| POST | `/api/auth/register` | Guest |
| POST | `/api/auth/login` | Guest |
| GET | `/api/auth/me` | User |
| POST | `/api/auth/change-password` | User |
| PUT | `/api/auth/profile` | User |

### Graphs
| Method | Endpoint | Actor |
|--------|----------|-------|
| POST | `/api/user/graphs/generate` | User |
| POST | `/api/user/graphs/preview` | User |
| POST | `/api/user/graphs/manual` | User |
| POST | `/api/user/graphs/import` | User |
| GET | `/api/user/graphs` | User |
| GET | `/api/user/graphs/{id}` | User |
| PUT | `/api/user/graphs/{id}` | User |
| DELETE | `/api/user/graphs/{id}` | User |
| GET | `/api/user/graphs/{id}/export/json` | User |
| GET | `/api/user/graphs/{id}/export/csv/matrix` | User |
| GET | `/api/user/graphs/{id}/export/csv/edgelist` | User |

### Algorithms
| Method | Endpoint | Actor |
|--------|----------|-------|
| GET | `/api/user/algorithms/available` | User |
| POST | `/api/user/algorithms/execute` | User |
| POST | `/api/user/algorithms/shortest-path/dijkstra` | User |
| POST | `/api/user/algorithms/shortest-path/bellman-ford` | User |
| POST | `/api/user/algorithms/shortest-path/astar` | User |
| POST | `/api/user/algorithms/shortest-path/compare` | User |
| POST | `/api/user/algorithms/mst/kruskal` | User |
| POST | `/api/user/algorithms/mst/prim` | User |
| POST | `/api/user/algorithms/mst/compare` | User |
| POST | `/api/user/algorithms/traversal/bfs` | User |
| POST | `/api/user/algorithms/traversal/dfs` | User |
| POST | `/api/user/algorithms/pagerank` | User |
| POST | `/api/user/algorithms/pagerank/top` | User |
| POST | `/api/user/algorithms/graph-coloring` | User |
| POST | `/api/user/algorithms/louvain-community` | User |
| POST | `/api/user/algorithms/clique/max` | User |
| POST | `/api/user/algorithms/clique/all-maximal` | User |

### Contribution (Contributor)
| Method | Endpoint | Actor |
|--------|----------|-------|
| GET | `/api/contributor/algorithms` | Contributor |
| POST | `/api/contributor/algorithms` | Contributor |
| POST | `/api/contributor/algorithms/draft` | Contributor |
| GET | `/api/contributor/algorithms/{id}` | Contributor |
| PUT | `/api/contributor/algorithms/{id}` | Contributor |
| DELETE | `/api/contributor/algorithms/{id}` | Contributor |
| POST | `/api/contributor/algorithms/{id}/run-tests` | Contributor |

### Admin
| Method | Endpoint | Actor |
|--------|----------|-------|
| GET | `/api/admin/dashboard` | Admin |
| GET | `/api/admin/stats` | Admin |
| GET | `/api/admin/stats/algorithm-submissions` | Admin |
| GET | `/api/admin/users` | Admin |
| GET | `/api/admin/users/{id}` | Admin |
| PATCH | `/api/admin/users/{id}/role` | Admin |
| PATCH | `/api/admin/users/{id}/status` | Admin |
| DELETE | `/api/admin/users/{id}` | Admin |
| DELETE | `/api/admin/users/bulk` | Admin |
| GET | `/api/admin/role-requests` | Admin |
| POST | `/api/admin/role-requests/{id}/approve` | Admin |
| POST | `/api/admin/role-requests/{id}/reject` | Admin |
| GET | `/api/admin/approvals` | Admin |
| GET | `/api/admin/approvals/{id}` | Admin |
| POST | `/api/admin/approvals/{id}/review` | Admin |
| POST | `/api/admin/approvals/{id}/run-tests` | Admin |
