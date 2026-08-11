# Plan: Tạo biểu đồ Use Case cho Graph Algorithm System

## Goal
Tạo biểu đồ Use Case tổng quan cho hệ thống Graph Algorithm System, giải thích các tác nhân và use case chính.

## Scope
- Biểu đồ Use Case UML chuẩn
- File output: `.drawio` XML + browser fallback URL
- Mô tả chi tiết các actors và use cases

## Actors (Tác nhân)

### 1. User (Người dùng)
- **Vai trò:** Người dùng chính của hệ thống
- **Mục đích:** Tương tác với hệ thống để quản lý đồ thị và chạy thuật toán
- **Quyền hạn:** Tất cả các chức năng cơ bản

### 2. Admin (Quản trị viên)
- **Vai trò:** Quản lý hệ thống và người dùng
- **Mục đích:** Quản lý CRUD operations và xem hiệu năng
- **Quyền hạn:** Chức năng quản trị

## Use Cases

### Nhóm 1: Quản lý đồ thị (Graph Management)
1. **Sinh đồ thị random** - Tạo đồ thị ngẫu nhiên với số đỉnh/ cạnh tùy chỉnh
2. **Tạo đồ thị thủ công** - Tạo đồ thị bằng cách thêm đỉnh/cạnh thủ công
3. **Import/Export đồ thị** - Nhập/xuất đồ thị dưới dạng JSON/CSV
4. **Quản lý CRUD** - Tạo, đọc, cập nhật, xóa đồ thị

### Nhóm 2: Thuật toán (Algorithms)
5. **Shortest Path** - Dijkstra, Bellman-Ford, A* tìm đường đi ngắn nhất
6. **MST** - Kruskal, Prim tìm cây khung nhỏ nhất
7. **Max Clique** - Bron-Kerbosch tìm clique lớn nhất
8. **PageRank** - Tính độ quan trọng của đỉnh

### Nhóm 3: Phân tích (Analysis)
9. **So sánh hiệu năng** - So sánh thời gian chạy giữa các thuật toán

## TODOs

- [ ] 1. Tạo file .drawio XML — tạo `graphapp-usecase.drawio` ở repo root, UML use case convention, system boundary bao quanh use cases, actors bên trái có connections
- [ ] 2. Validate + Export — chạy `validate.py`, export preview PNG (no `-e`, `--width 2000`), final PNG `-e -s 2` + `repair_png.py`, tạo viewer URL bằng `encode_drawio_url.py`
- [ ] 3. Document explanation — giải thích từng actor và vai trò, mô tả ngắn gọn từng use case (giao trong final response của orchestrator)

## Expected Output
1. File `graphapp-usecase.drawio` 
2. Browser URL để xem diagram
3. Giải thích chi tiết các actors và use cases

## Notes
- Draw.io CLI không có trên Windows → dùng browser fallback
- Diagram sử dụng UML standard shapes
- Color coding: Blue (User), Purple (Admin), Green (Graph Management), Yellow (Algorithms), Red (Analysis)
