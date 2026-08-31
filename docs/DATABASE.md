# Database — Graph Algorithm System

> Schema được suy từ JPA entity model (nguồn: `docs/ARCHITECTURE.md` §4 + GitNexus graph).
> Dự án dùng `spring.jpa.hibernate.ddl-auto=update` → **schema == các `@Entity`**, không có
> Flyway/Liquibase. Mọi bảng dưới đều có tiền tố/định danh chuẩn Hibernate.

## 1. Tổng quan

- **Engine**: MySQL 8.0, DB `graph_db` (URL `createDatabaseIfNotExist=true` nên DB tự tạo).
- **ORM**: JPA/Hibernate (Spring Boot 3.2). 9 bảng tương ứng 9 JPA repositories.
- **Physical naming**: camelCase (field/entity) → snake_case. Vd `AlgorithmDefinition` → `algorithm_definition`, `createdAt` → `created_at`, `displayName` → `display_name`.
- **Enums**: lưu trong cột của bảng chứa (không tách bảng riêng).
- **Connection pool**: Hikari (max 10 / min 5).
- **Không migration**: thay đổi schema bằng sửa `@Entity`; cẩn trọng trên DB có dữ liệu.

## 2. Sơ đồ quan hệ (ER)

```
users 1───* graphs 1───* vertices
                1───* edges        (edge.source → vertex, edge.target → vertex)

users 1───* algorithm_definitions   (*─── test_cases / input_parameters : JSON)
users 1───* algorithm_executions
users 1───* activity_logs
users 1───* notifications            (notification có thể per-user hoặc per-role)
users 1───* role_upgrade_requests
```

## 3. Bảng

### 3.1 `users`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | auto-generated |
| `email` | varchar | unique, đăng nhập |
| `username` | varchar | |
| `password` | varchar | BCrypt hash |
| `display_name` | varchar | |
| `role` | enum | `USER` / `CONTRIBUTOR` / `ADMIN` |
| `status` | enum | trạng thái tài khoản |
| `created_at` | datetime | |
| `last_active_at` | datetime | |

### 3.2 `graphs`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `name` | varchar | |
| `user_id` | FK → `users` | chủ sở hữu; cô lập dữ liệu per-user |
| `type` | enum | `DIRECTED` / `UNDIRECTED` |
| `model_type` | enum | |
| `layout_style` | varchar | |
| `weighted` | boolean | |
| `vertex_count` | int | |
| `edge_count` | int | |
| `created_at` | datetime | |

> `vertices` + `edges` là `@OneToMany` **EAGER** — đồ thị lớn nạp toàn bộ RAM (xem ARCHITECTURE §11).

### 3.3 `vertices`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `graph_id` | FK → `graphs` | |
| `label` | varchar | |
| `position_x` | double | tọa độ |
| `position_y` | double | tọa độ |

### 3.4 `edges`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `graph_id` | FK → `graphs` | |
| `source` | FK → `vertices` | |
| `target` | FK → `vertices` | |
| `weight` | double | |

### 3.5 `algorithm_definitions`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `name` | varchar | |
| `source` | enum | `BUILTIN` / `CONTRIBUTED` |
| `builtin_service_name` | varchar | ánh xạ service JGraphT (builtin) |
| `language` | enum | `JAVA` / `PYTHON` / `CPP` (contributed) |
| `source_code` | TEXT | mã đóng góp |
| `test_cases` | JSON | embeddable `TestCase` |
| `input_parameters` | JSON | embeddable `InputParameter` |
| `description` | varchar | |
| `category` | varchar | SHORTEST_PATH, MST, … |
| `visualization_type` | varchar | |
| `time_complexity` | varchar | |
| `space_complexity` | varchar | |
| `supported_graph_types` | JSON | |
| `processing_logic` | TEXT | fallback cho legacy rows |
| `visualization_config` | JSON | |
| `status` | enum | `ApprovalStatus` (DRAFT/PENDING/APPROVED/REJECTED) |
| `submitted_by` | FK → `users` | |
| `reviewed_by` | FK → `users` | |
| `review_feedback` | varchar | |
| `quality_rating` | int | |
| `created_at` / `updated_at` | datetime | |

### 3.6 `algorithm_executions`
Bảng log mỗi lần chạy thuật toán. Ghi nhận liên kết `user` / `graph` / thuật toán, `success` (boolean), `execution_time_ms`, kết quả (`result`, JSON/TEXT), `created_at`.

### 3.7 `role_upgrade_requests`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `user_id` | FK → `users` | user xin nâng vai |
| `status` | enum | `UpgradeStatus` |
| `review_note` | varchar | ghi chú khi duyệt/từ chối |
| `cv` | reference | đường dẫn CV (upload) |
| `created_at` / `reviewed_at` | datetime | |

### 3.8 `activity_logs`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `user_id` | FK → `users` | nullable |
| `action` | enum | `ActivityAction` (USER_LOGIN, USER_REGISTER, …) |
| `details` | varchar/JSON | thông tin audit |
| `created_at` | datetime | |

### 3.9 `notifications`
| Trường | Kiểu | Ghi chú |
|---|---|---|
| `id` | PK | |
| `user_id` | FK → `users` | nullable — nếu null thì theo `role` (per-role) |
| `role` | enum | vai đích (vd thông báo cho mọi ADMIN) |
| `type` | varchar | |
| `message` | varchar | |
| `read` | boolean | đã đọc hay chưa |
| `created_at` | datetime | |

## 4. Enums (lưu trong cột)

| Enum | Giá trị |
|---|---|
| `Role` | USER, CONTRIBUTOR, ADMIN |
| `AlgorithmSource` | BUILTIN, CONTRIBUTED |
| `ApprovalStatus` | DRAFT, PENDING, APPROVED, REJECTED |
| `UpgradeStatus` | (chờ / duyệt / từ chối) |
| `UserStatus` | ACTIVE, INACTIVE, SUSPENDED |
| `GraphType` | DIRECTED, UNDIRECTED |
| `GraphModelType` | (loại mô hình đồ thị) |
| `VisualizationType` | (kiểu trực quan hóa) |
| `ActivityAction` | USER_LOGIN, USER_REGISTER, … |
| `Language` | JAVA, PYTHON, CPP |

## 5. Quan hệ & ràng buộc

- `users` 1—* `graphs`, `algorithm_definitions`, `algorithm_executions`, `activity_logs`, `notifications`, `role_upgrade_requests`.
- `graphs` 1—* `vertices`, `edges`; `edge.source` / `edge.target` → `vertices`.
- `algorithm_definitions.submitted_by` / `reviewed_by` → `users`.
- FK do Hibernate quản lý tự động; **không** có migration thủ công.

## 6. Lưu ý quan trọng

- **EAGER fetch** `Graph.vertices` / `edges` — đồ thị lớn nạp toàn bộ vào RAM; giới hạn `max-vertices/edges` (`app.algorithm.*`).
- **JSON columns** (`algorithm_definitions`) → kiểu `JSON` của MySQL; lưu `TestCase` / `InputParameter` / config dạng embeddable.
- **Không Flyway/Liquibase** — schema tự sinh qua `ddl-auto=update`; thay entity trên DB có data cần cẩn trọng (không rollback tự động).
- **Tên bảng/cột** theo snake_case (Spring physical naming strategy).
