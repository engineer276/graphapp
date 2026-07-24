# Fix: Contributor Test Case Execution — Empty Output

## Tóm tắt vấn đề

Khi nhấn "Run Tests" trên trang Contributor, mọi test case đều FAIL với Actual Output rỗng và không có Error Log. Plan cũ (`contributor_test_bug_fix.md`) đã phân tích đúng nhưng **chưa được áp dụng vào code**.

---

## Phân tích root cause (Phase 3 — Diagnosing Bugs Skill)

### 🔴 Bug #1 — Windows path không hợp lệ trong Docker volume mount (CRITICAL)

**File:** [`CodeExecutionService.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/CodeExecutionService.java#L58)

**Đang chạy local (non-Docker):** Backend Spring Boot chạy trực tiếp trên Windows. `Files.createTempDirectory("sandbox-")` tạo path:
```
C:\Users\Hieu\AppData\Local\Temp\sandbox-12345678
```

Dòng 58 dùng path đó trực tiếp:
```java
"-v", workDir.toAbsolutePath().toString() + ":/code",
// → "-v", "C:\Users\Hieu\AppData\...\sandbox-xxx:/code"  ← INVALID!
```

Docker Desktop trên Windows yêu cầu format:
```
/c/Users/Hieu/AppData/Local/Temp/sandbox-xxx
```

**Consequence chain:**
1. Volume `/code` không mount → `/code/solution.py` không tồn tại trong container
2. Script `python /code/solution.py < /code/input.txt > /code/stdout.txt 2> /code/stderr.txt` → exit code 1
3. Vì `/code` không mount, `stdout.txt` và `stderr.txt` không được tạo trên host
4. `Files.exists(stdoutFile)` = false → `stdout = ""`
5. `Files.exists(stderrFile)` = false → `stderr = ""`
6. → `actualOutput = ""`, `log = ""` ← **Đây là triệu chứng user thấy**

### 🔴 Bug #2 — Sandbox images chưa được build (PROBABLE)

**docker-compose.yml** line 82–104: sandbox images có `profiles: ["sandbox"]`, nghĩa là **không tự động build** khi chạy `docker-compose up`.

Phải build riêng:
```bash
docker compose --profile sandbox build
```

Nếu images `graph-sandbox-python:latest` chưa tồn tại → `docker run` sẽ fail → empty output.

### 🟡 Bug #3 — Sandbox tmp volume (khi chạy qua Docker)

Khi backend chạy **trong Docker container** (production setup), `sandbox-tmp` được mount vào `/tmp/sandbox` nhưng `CodeExecutionService` dùng `Files.createTempDirectory("sandbox-")` → path là `/tmp/sandbox-xxx` (khác `/tmp/sandbox/xxx`). Volume mount không matching. Tuy nhiên, user đang chạy **local** nên đây chỉ là secondary issue.

---

## User Review Required

> [!IMPORTANT]
> **Cần xác nhận:** Backend đang chạy **local** (Maven/JAR trực tiếp trên Windows) hay chạy **qua Docker** (docker-compose)?
> - Local → Fix #1 (Windows path) là P0
> - Docker → Fix #2 (sandbox tmp volume) và Fix #1 đều cần fix

> [!WARNING]
> Fix #1 (Windows path conversion) chỉ cần áp dụng khi backend chạy trực tiếp trên Windows. Nếu backend chạy trong Docker, path sẽ là Linux path và không cần convert.
> Tuy nhiên, fix này có thể detect tự động qua OS check, nên **an toàn để apply unconditionally**.

---

## Proposed Changes

### Component 1: Backend — CodeExecutionService (P0 Fix)

#### [MODIFY] [CodeExecutionService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/CodeExecutionService.java)

**Thêm 1 helper method + sửa 1 dòng:**

```diff
-        "-v", workDir.toAbsolutePath().toString() + ":/code",
+        "-v", toDockerMountPath(workDir) + ":/code",
```

```java
// Thêm private method vào class:
private static String toDockerMountPath(Path path) {
    String abs = path.toAbsolutePath().toString();
    // Convert Windows path C:\Foo\Bar → /c/Foo/Bar for Docker Desktop on Windows
    if (abs.length() >= 2 && abs.charAt(1) == ':') {
        char drive = Character.toLowerCase(abs.charAt(0));
        String rest = abs.substring(2).replace('\\', '/');
        return "/" + drive + rest;
    }
    return abs; // Linux/Mac path: unchanged
}
```

**Số dòng thay đổi:** +7 dòng (1 method), -1 dòng, +1 dòng = net +7

---

### Component 2: Docker — Build sandbox images (P0 Setup)

Không có code change — đây là bước **một lần** để build images:

```powershell
cd d:\graphappbackup\graphapp
docker compose --profile sandbox build
```

Xác nhận bằng:
```powershell
docker images | Select-String "graph-sandbox"
# → Phải thấy: graph-sandbox-python, graph-sandbox-java, graph-sandbox-cpp
```

---

### Component 3: Frontend — Hiển thị error log rõ hơn (P1 UX)

**File:** [`AlgorithmEditor.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L395-L399)

Đã có hint message ở lines 395–399. Cần thêm **link** hoặc **command** rõ ràng hơn. Nhưng đây là **nice-to-have**, không phải blocker.

---

## Verification Plan

### Bước 1 — Build sandbox images
```powershell
docker compose --profile sandbox build
docker images | findstr "graph-sandbox"
```
**Expected:** 3 images hiển thị (python, java, cpp)

### Bước 2 — Restart backend sau khi apply Fix #1
```powershell
# Nếu chạy local:
mvn spring-boot:run
# Hoặc restart service đang chạy
```

### Bước 3 — Diagnose curl test (verify fix hoạt động)
```powershell
# Login
$r = Invoke-WebRequest -Uri "http://localhost:8080/api/auth/login" `
  -Method POST -ContentType "application/json" `
  -Body '{"username":"demo","password":"demo123"}' | ConvertFrom-Json
$token = $r.token

# Test với code echo đơn giản
Invoke-WebRequest -Uri "http://localhost:8080/api/contributor/algorithms/14/run-tests" `
  -Method POST `
  -Headers @{Authorization="Bearer $token"; "Content-Type"="application/json"} `
  -Body '{"testCases":[{"input":"{\"x\":1}","expectedOutput":"{\"x\":1}"}],"sourceCode":"import json,sys\nprint(sys.stdin.read().strip())","language":"PYTHON"}' `
  | ConvertFrom-Json | ConvertTo-Json -Depth 5
```
**Expected:** `results[0].actualOutput = "{\"x\":1}"`, `results[0].passed = true`

### Bước 4 — UI test
- Mở `http://localhost:3000/contributor/algorithms/14/edit`
- Nhấn **Run Tests**
- **Expected:** Test Case #1 hiển thị PASS với Actual Output có giá trị

---

## Thứ tự thực hiện

| # | Việc làm | File/Command | Verify |
|---|---|---|---|
| 1 | Build sandbox images | `docker compose --profile sandbox build` | `docker images \| grep sandbox` |
| 2 | Apply Fix #1 vào `CodeExecutionService.java` | Thêm `toDockerMountPath()` + sửa dòng 58 | Code compile |
| 3 | Restart backend | `mvn spring-boot:run` | Backend up |
| 4 | Chạy curl test | Script bước 3 | `passed=true` |
| 5 | Test UI | Browser | Test pass hiển thị xanh |
