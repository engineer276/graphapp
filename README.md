# GraphApp

GraphApp là ứng dụng web để tạo đồ thị, quan sát từng bước chạy thuật toán và so sánh kết quả trên cùng một đồ thị. Project gồm giao diện React, API Spring Boot và cơ sở dữ liệu MySQL.

## Chức năng

| Vai trò | Thao tác trên giao diện |
| --- | --- |
| Người dùng | Đăng ký, đăng nhập, quản lý hồ sơ và thông báo. Tạo, sửa, xóa và xem lịch sử đồ thị. Chạy, trực quan hóa và so sánh thuật toán. Có thể gửi yêu cầu trở thành cộng tác viên kèm CV PDF. |
| Cộng tác viên | Có các chức năng đồ thị của người dùng. Soạn thuật toán bằng Java, Python hoặc C++, lưu bản nháp, khai báo và chạy ca kiểm thử, gửi thuật toán để quản trị viên xét duyệt. |
| Quản trị viên | Xem bảng điều khiển và thống kê, quản lý tài khoản, xét duyệt yêu cầu nâng vai trò, chạy kiểm thử và duyệt hoặc từ chối thuật toán đóng góp. |

**Đồ thị.** Tạo thủ công hoặc sinh tự động theo mô hình ngẫu nhiên, đầy đủ, lưới, cây, Barabási–Albert, Watts–Strogatz hoặc hai phía. Có thể xem trước khi lưu, chọn đồ thị có hướng hoặc vô hướng và bật trọng số. API nhập và xuất JSON, CSV danh sách cạnh và CSV ma trận kề. Màn hình xem đồ thị hỗ trợ tải JSON, CSV, PNG và SVG.

**Thuật toán.** Chạy thuật toán tích hợp và xem các bước minh họa khi kết quả có dữ liệu phát lại. Màn hình so sánh chạy các thuật toán cùng nhóm trên một đồ thị và hiển thị kết quả cùng thời gian chạy. Danh sách so sánh hỗ trợ cả thuật toán tích hợp và đóng góp đã duyệt.

| Nhóm | Thuật toán hoặc chức năng |
| --- | --- |
| Đường đi ngắn nhất | Dijkstra, Bellman–Ford, A* |
| Duyệt đồ thị | BFS, DFS |
| Cây khung nhỏ nhất | Kruskal, Prim |
| Clique | Tìm clique lớn nhất và liệt kê các clique cực đại |
| Xếp hạng đỉnh | PageRank và danh sách đỉnh quan trọng nhất |
| Tô màu và phân cụm | Tô màu đồ thị, phát hiện cộng đồng bằng Label Propagation, phân cụm có ràng buộc |
| Lập trình ràng buộc | Sinh đồ thị ràng buộc và tìm phép gán cho các biến bằng CP Solver |

## Chạy ứng dụng

```bash
git clone --recurse-submodules https://github.com/engineer276/graphapp.git
cd graphapp
```

### Docker Compose

Cần Docker và Docker Compose. Từ thư mục gốc, chạy:

```bash
docker compose up -d --build
```

- Giao diện: <http://localhost>
- Backend: <http://localhost:8080>
- MySQL: cổng `3306`

Để chạy thuật toán đóng góp hoặc kiểm thử mã Java, Python và C++, build thêm các image sandbox trên cùng Docker daemon:

```bash
docker compose --profile sandbox build
```

Backend khởi chạy container sandbox qua Docker socket. Các image sandbox thuộc profile riêng và cần được build trước khi dùng chức năng chạy mã. Xem log backend bằng `docker compose logs -f backend`.

### Chạy local

Cần JDK 17, Node.js và npm, cùng MySQL 8.0 đang chạy. Tạo tài khoản MySQL có quyền trên database `graph_db`. Cấu hình mặc định kết nối tới `localhost:3306` và có thể tạo database nếu tài khoản có quyền. Dùng biến môi trường `DB_USERNAME` và `DB_PASSWORD` để truyền thông tin kết nối. Backend dùng JPA để cập nhật schema từ các entity Java.

Chạy backend tại thư mục gốc:

```bash
./mvnw spring-boot:run
```

Trên Windows PowerShell, dùng `.\mvnw.cmd spring-boot:run`. Maven Wrapper có sẵn trong repo.

Mở terminal khác để chạy frontend:

```bash
cd frontend
npm ci
npm run dev
```

Mở <http://localhost:3000>. Vite chuyển tiếp các request `/api` sang backend tại `localhost:8080`.

## API

Khi backend đang chạy, mở [Swagger UI](http://localhost:8080/swagger-ui.html) hoặc [OpenAPI JSON](http://localhost:8080/api-docs) để xem endpoint và cấu trúc request. Đăng nhập bằng `POST /api/auth/login`, lấy trường `token` trong phản hồi và gửi header `Authorization: Bearer <token>` cho các API yêu cầu đăng nhập.

| Đường dẫn | Chức năng |
| --- | --- |
| `/api/auth` | Đăng ký, đăng nhập, xem và cập nhật hồ sơ, đổi mật khẩu |
| `/api/user/graphs` | Quản lý đồ thị, sinh và xem trước, nhập và xuất dữ liệu |
| `/api/user/algorithms` | Danh mục thuật toán, chạy thuật toán qua `POST /execute`, so sánh qua `POST /compare` |
| `/api/contributor/algorithms` | Quản lý bản đóng góp và chạy ca kiểm thử |
| `/api/user/request-upgrade`, `/api/user/role-request` | Gửi và theo dõi yêu cầu nâng vai trò |
| `/api/notifications` | Danh sách thông báo, số chưa đọc và đánh dấu đã đọc |
| `/api/admin` | Thống kê, quản lý tài khoản và xét duyệt |

## Cấu trúc và kiểm thử

| Thư mục | Nội dung |
| --- | --- |
| `src/main/java/com/graphapp/` | Backend Java 17, Spring Boot, Spring Security với JWT, Spring Data JPA và JGraphT. Điểm khởi động là `com.graphapp.GraphappApplication`. |
| `src/test/` | Kiểm thử backend bằng JUnit và Mockito. Cấu hình kiểm thử có H2. |
| `frontend/` | Giao diện React và Vite, dùng Tailwind CSS và Cytoscape.js. |
| `docker/sandbox/` | Dockerfile cho môi trường chạy mã Java, Python và C++. |

Chạy kiểm thử backend từ thư mục gốc bằng `./mvnw test` (Windows: `.\mvnw.cmd test`). Có thể chạy riêng một lớp, ví dụ `./mvnw -Dtest=GraphGeneratorTest test`. Các ca kiểm thử chạy sandbox thực tế cần Docker và image tương ứng.

Chạy các kiểm tra frontend từ thư mục `frontend/`:

```bash
npm test
npm run lint
npm run build
```
