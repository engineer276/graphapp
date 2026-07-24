# CodeExecutionService — Windows ProcessBuilder/pipe fix

## Bug
Java `ProcessBuilder` trên Windows Docker Desktop không thể đọc stdout/stderr từ docker container qua pipe.
`process.getInputStream()` trả về empty string dù container chạy thành công (exit code 0).
Cả stdout và stderr đều empty.

## Root cause
Trên Windows, pipe giữa Java `ProcessBuilder` và Docker CLI bị lỗi khi đọc output từ container.
`BufferedReader.readLine()` không đọc được dữ liệu từ pipe mặc dù process chạy thành công.
Lỗi xảy ra trên cả `docker run -i` (interactive) và `docker run` không `-i`.

## Fix
Thay thế toàn bộ cơ chế pipe bằng **bind mount + file I/O**:
1. Tạo temp directory trên host (`Files.createTempDirectory`)
2. Viết source code + input trực tiếp vào directory (Java file I/O)
3. Mount directory vào container (`-v host_path:/code`)
4. Trong container, redirect stdout/stderr ra file (`> /code/stdout.txt 2> /code/stderr.txt`)
5. Đọc kết quả từ file trên host (`Files.readString`)
6. Dọn dẹp temp directory sau khi hoàn tất

## Key changes
- `CodeExecutionService.execute()` — bind mount thay vì docker volume + pipe
- Xoá `exec()`, `execWithInput()`, `dockerCp()` (không còn dùng)
- Giữ lại `readAll()` + `truncate()` (pre-existing API, test dùng reflection)
- Loại bỏ `CompletableFuture` (không cần async read)
- Redirect stderr về file thay vì dùng `redirectErrorStream`

## Files affected
- `src/main/java/com/graphapp/service/execution/CodeExecutionService.java` — core fix
- `src/test/java/com/graphapp/service/execution/CodeExecutionServiceTest.java` — added `executePythonPrintOk` + `executePythonReadsInput` integration tests

## Tests
- `CodeExecutionServiceTest`: 8 tests (6 unit + 2 integration) — all pass
- Full suite: 33 tests (trừ `GraphappApplicationTests` cần MySQL) — all pass
