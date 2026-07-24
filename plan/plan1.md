# Plan1 — Fix "Actual Output empty" khi Run Tests

## Root cause hypothesis

Java `ProcessBuilder` trên Windows gặp vấn đề khi pipe stdin/stdout qua docker CLI, dẫn đến `readAll(process.getInputStream())` trả về chuỗi rỗng dù container chạy thành công.

**Đã xác nhận:**
- Docker chạy tốt, sandbox images (`graph-sandbox-python:latest`) đã build
- Code Python + input hoạt động đúng khi chạy trực tiếp từ CLI
- Chỉ lỗi khi đi qua Java backend (`CodeExecutionService`)

## Steps

### Step 1 — Xác định exact error

- Thêm `[DEBUG]` log vào `CodeExecutionService.execute()` tại:
  - Sau `copyProc.waitFor()` → log `copyExitCode`, `copyStderr`
  - Sau `process.waitFor()` → log `exitCode`, `stdout.length()`, `stderr.length()`, `timedOut`
- Chạy lại test → đọc backend console log
- Mở "Show run log" trên UI để kiểm tra `stderr` nếu có

### Step 2 — Tuỳ theo kết quả Step 1

| Nếu | Thì |
|---|---|
| `exitCode=0` và `stdout=""` | Lỗi pipe stdout trên Windows. Fix: thay `ProcessBuilder` pipe bằng `docker exec` đọc từ file, hoặc dùng `redirectOutput(ProcessBuilder.Redirect.PIPE)` + `BufferedReader` |
| `exitCode≠0` và `stderr` có nội dung | Container crash. Fix: sửa code Python hoặc kiểm tra Dockerfile |
| `timedOut=true` | Tăng `app.sandbox.timeout-seconds` trong `application.properties` |
| copy step fail | Kiểm tra Docker volume mount trên Windows/WSL2 |

### Step 3 — Fix cụ thể

- Nếu là lỗi pipe: sửa `CodeExecutionService.java` — thay `readAllBytes()` bằng `BufferedReader` + `readLine()` loop để đảm bảo flush
- Nếu là lỗi khác: sửa tương ứng

### Step 4 — Regression test

- Tạo test đơn giản nhất Python: `print("ok")`, input `{}`, expected `"ok"`
- Chạy qua form UI để xác nhận sandbox hoạt động end-to-end
- Sau đó chạy lại Example 3 (MST/Kruskal)

### Step 5 — Cleanup

- Gỡ toàn bộ `[DEBUG]` logs
- Xoá Docker volume test tạm (nếu có)
- Cập nhật `CLAUDE.md` / `AGENTS.md` nếu phát hiện quy tắc mới
