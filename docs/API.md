# API — Graph Algorithm System

> Tài liệu tham chiếu các endpoint REST. Nguồn sự thật: route map trích từ controller thực tế
> (GitNexus `route_map`), đối chiếu `docs/ARCHITECTURE.md` §5 (ma trận phân quyền) và `docs/PRD.md`.
> Mọi route dưới đều có tiền tố chung `/api`.

## 1. Tổng quan

- **Base path**: `/api`.
- **Content-Type**: `application/json` (request/response).
- **Auth**: JWT Bearer — header `Authorization: Bearer <token>`; stateless (`SecurityConfig`, `JwtAuthenticationFilter`).
- **Lỗi chuẩn**:
  - `401 {"error":"Unauthorized"}` (`AuthenticationEntryPoint`).
  - `403 {"error":"Forbidden"}` (`AccessDeniedHandler`).
  - Lỗi nghiệp vụ trả `ErrorResponse` (vd `{error, message}`).
- **Swagger UI**: `/swagger-ui.html`; OpenAPI: `/api-docs`.

## 2. Ma trận phân quyền (SecurityConfig)

| Pattern | Quyền |
|---|---|
| `/api/auth/**`, `/api/public/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/api-docs/**`, `/actuator/**` | permitAll (guest) |
| `/api/admin/**` | ADMIN |
| `/api/contributor/**` | CONTRIBUTOR hoặc ADMIN |
| `/api/user/algorithms/**` | USER hoặc CONTRIBUTOR |
| `GET /api/user/role-request` | USER hoặc CONTRIBUTOR |
| `/api/user/graphs/**` | USER, CONTRIBUTOR hoặc ADMIN (chỉ chủ sở hữu truy cập đồ thị) |
| `/api/user/**` | USER |
| còn lại | authenticated |

> `me` / `change-password` / `profile` yêu cầu JWT hợp lệ dù nằm dưới `/api/auth`.

## 3. Auth & Public

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| POST | `/api/auth/login` | Guest | Đăng nhập, trả `AuthResponse{token, user}` |
| POST | `/api/auth/register` | Guest | Đăng ký user mới |
| GET | `/api/auth/me` | USER | Lấy thông tin user hiện tại |
| POST | `/api/auth/change-password` | USER | Đổi mật khẩu |
| PUT | `/api/auth/profile` | USER | Cập nhật profile (displayName, …) |
| GET | `/api/public/stats` | Guest | Thống kê công khai (trang landing) |

## 4. Graph (User)

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| POST | `/api/user/graphs/generate` | USER | Sinh đồ thị ngẫu nhiên |
| POST | `/api/user/graphs/preview` | USER | Xem trước đồ thị (không lưu) |
| POST | `/api/user/graphs/manual` | USER | Tạo thủ công (editor/JSON) |
| GET | `/api/user/graphs/{id}` | USER | Đọc chi tiết đồ thị |
| PUT | `/api/user/graphs/{id}` | USER | Cập nhật đồ thị |
| DELETE | `/api/user/graphs/{id}` | USER | Xóa đồ thị |
| POST | `/api/user/graphs/{id}/cluster` | USER | Phân cụm đồ thị |
| POST | `/api/user/graphs/import` | USER | Import JSON/CSV |
| GET | `/api/user/graphs/{id}/export/json` | USER | Export JSON |
| GET | `/api/user/graphs/{id}/export/csv/matrix` | USER | Export CSV ma trận |
| GET | `/api/user/graphs/{id}/export/csv/edgelist` | USER | Export CSV edge list |

## 5. Thuật toán (Algorithm)

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/api/user/algorithms/available` | USER/CONTRIBUTOR | Danh sách thuật toán (builtin + contributed APPROVED) |
| POST | `/api/user/algorithms/execute` | USER/CONTRIBUTOR | Chạy thuật toán (BUILTIN/CONTRIBUTED) qua `AlgorithmExecutionDispatcher` |
| POST | `/api/user/algorithms/shortest-path/dijkstra` | USER/CONTRIBUTOR | Dijkstra |
| POST | `/api/user/algorithms/shortest-path/bellman-ford` | USER/CONTRIBUTOR | Bellman-Ford |
| POST | `/api/user/algorithms/shortest-path/astar` | USER/CONTRIBUTOR | A* |
| POST | `/api/user/algorithms/shortest-path/compare` | USER/CONTRIBUTOR | So sánh nhanh Shortest Path |
| POST | `/api/user/algorithms/mst/kruskal` | USER/CONTRIBUTOR | Kruskal (MST) |
| POST | `/api/user/algorithms/mst/prim` | USER/CONTRIBUTOR | Prim (MST) |
| POST | `/api/user/algorithms/mst/compare` | USER/CONTRIBUTOR | So sánh nhanh MST |
| POST | `/api/user/algorithms/compare` | USER/CONTRIBUTOR | So sánh ≥2 thuật toán cùng category |
| POST | `/api/user/algorithms/clique/max` | USER/CONTRIBUTOR | Max Clique (Bron-Kerbosch) |
| POST | `/api/user/algorithms/clique/all-maximal` | USER/CONTRIBUTOR | All Maximal Cliques |
| POST | `/api/user/algorithms/pagerank` | USER/CONTRIBUTOR | PageRank |
| POST | `/api/user/algorithms/pagerank/top` | USER/CONTRIBUTOR | Top-N quan trọng nhất |
| POST | `/api/user/algorithms/graph-coloring` | USER/CONTRIBUTOR | Tô màu (M-coloring / greedy) |
| POST | `/api/user/algorithms/louvain-community` | USER/CONTRIBUTOR | Phát hiện cộng đồng (Louvain) |
| POST | `/api/user/algorithms/constrained-clustering` | USER/CONTRIBUTOR | CC++ Constrained Clustering |
| POST | `/api/user/algorithms/traversal/bfs` | USER/CONTRIBUTOR | BFS |
| POST | `/api/user/algorithms/traversal/dfs` | USER/CONTRIBUTOR | DFS |

Request chuẩn: `AlgorithmExecuteRequest{algorithmId|slug, graphId, sourceVertex, targetVertex, parameters}` (xem ARCHITECTURE §6). Response: `AlgorithmResult{result, steps[], statistics, visualizationType, success, errorMessage}`.

## 6. Đóng góp thuật toán (Contributor)

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| POST | `/api/contributor/algorithms/draft` | CONTRIBUTOR/ADMIN | Lưu draft thuật toán đóng góp |
| GET | `/api/contributor/algorithms/{id}` | CONTRIBUTOR/ADMIN | Chi tiết thuật toán của tôi |
| PUT | `/api/contributor/algorithms/{id}` | CONTRIBUTOR/ADMIN | Sửa thuật toán |
| DELETE | `/api/contributor/algorithms/{id}` | CONTRIBUTOR/ADMIN | Xóa thuật toán |
| POST | `/api/contributor/algorithms/{id}/run-tests` | CONTRIBUTOR/ADMIN | Chạy test case qua sandbox |

## 7. User Profile & Nâng vai

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/api/user/role-request` | USER/CONTRIBUTOR | Xem trạng thái yêu cầu nâng vai |
| POST | `/api/user/request-upgrade` | USER | Gửi yêu cầu nâng lên Contributor (kèm CV) |
| POST | `/api/user/upload-cv` | USER | Upload CV (`multipart/form-data`) |

## 8. Thông báo (Notifications)

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/api/notifications/unread-count` | USER | Đếm thông báo chưa đọc |
| POST | `/api/notifications/{id}/read` | USER | Đánh dấu đã đọc |
| POST | `/api/notifications/read-all` | USER | Đánh dấu tất cả đã đọc |

## 9. Admin

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/api/admin/dashboard` | ADMIN | Thống kê dashboard |
| GET | `/api/admin/stats` | ADMIN | Thống kê tổng quan |
| GET | `/api/admin/stats/algorithm-submissions` | ADMIN | Danh sách đóng góp thuật toán |
| GET | `/api/admin/approvals` | ADMIN | Danh sách chờ duyệt |
| GET | `/api/admin/approvals/{id}` | ADMIN | Chi tiết duyệt |
| POST | `/api/admin/approvals/{id}/review` | ADMIN | Duyệt/từ chối + feedback + quality rating |
| POST | `/api/admin/approvals/{id}/run-tests` | ADMIN | Chạy test sandbox khi review |
| GET | `/api/admin/users` | ADMIN | Danh sách user (phân trang/tìm kiếm) |
| GET | `/api/admin/users/{id}` | ADMIN | Chi tiết user |
| PATCH | `/api/admin/users/{id}/role` | ADMIN | Đổi vai trò |
| PATCH | `/api/admin/users/{id}/access-control` | ADMIN | Khóa/mở truy cập |
| PATCH | `/api/admin/users/{id}/status` | ADMIN | Đổi trạng thái (active/inactive/suspended) |
| DELETE | `/api/admin/users/{id}` | ADMIN | Xóa user |
| DELETE | `/api/admin/users/bulk` | ADMIN | Xóa hàng loạt |
| GET | `/api/admin/role-requests` | ADMIN | Danh sách yêu cầu nâng vai |
| POST | `/api/admin/role-requests/{id}/approve` | ADMIN | Duyệt nâng vai |
| POST | `/api/admin/role-requests/{id}/reject` | ADMIN | Từ chối nâng vai (+ reviewNote) |
| GET | `/api/admin/role-requests/{id}/cv` | ADMIN | Tải CV của user |
