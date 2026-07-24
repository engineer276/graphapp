# Phân tích lỗi & Kế hoạch sửa: Contributor "Some tests failed"

> **File liên quan:** `frontend/src/pages/Contributor/AlgorithmEditor.jsx`,
> `src/main/java/com/graphapp/service/execution/CodeExecutionService.java`,
> `src/main/java/com/graphapp/service/execution/TestCaseRunner.java`

---

## 1. Mô tả lỗi quan sát được

| Trường | Giá trị |
|---|---|
| URL | `http://localhost:3000/contributor/algorithms/14/edit` |
| Algorithm | MST / Kruskal (Python) |
| Thông báo | Some tests failed. Fix the issues before submitting. |
| Actual Output | rỗng |
| Test Case #1 | FAIL |

---

## 2. Log thực tế sau lần test đầu tiên

```
Some tests failed
Test 1: FAIL
  Expected: {"mst": [[0,1,1],[2,3,1],[1,2,2]]}
  Actual:   (rỗng — không có gì sau "Actual:")
  (không có dòng "Log:" nào)
```

**Quan trọng:** Docker đang chạy (không có lỗi "Docker is not available"). Test đã execute nhưng:
- `actualOutput` = rỗng
- `result.log` (stderr) = rỗng hoặc không có

---

## 3. Root cause analysis v2

### Hypothesis #1 — MOST LIKELY: Windows path trong Docker volume mount

**File:** `CodeExecutionService.java` line 58:

```java
"-v", workDir.toAbsolutePath().toString() + ":/code"
```

Trên Windows, `Files.createTempDirectory("sandbox-")` tạo thư mục:
```
C:\Users\Hieu\AppData\Local\Temp\sandbox-12345678
```

Docker trên Windows yêu cầu path format:
- `/c/Users/Hieu/AppData/Local/Temp/sandbox-xxx` (Git Bash / Docker Desktop)
- `/mnt/c/Users/...` (WSL2)

**Không phải** `C:\Users\...` (Windows native path).

**Chain of failure:**
1. Volume `/code` không mount được → `/code/input.txt` không tồn tại trong container
2. `sh -c "python /code/solution.py < /code/input.txt > /code/stdout.txt 2> /code/stderr.txt"` → lỗi "No such file"
3. Vì stdout/stderr cũng redirect vào `/code` (không mount được), không file nào được tạo trên host
4. `Files.exists(stdoutFile)` = false → `stdout = ""`
5. `Files.exists(stderrFile)` = false → `stderr = ""`
6. `exitCode != 0` → `isSuccess() = false` → `passed = false`, `log = ""`

**Đây giải thích tại sao cả Actual Output lẫn Error Log đều rỗng.**

---

### Hypothesis #2 — Python code crash silent

Nếu volume mount ổn nhưng Python crash trước `print()`:
- `stdout.txt` = rỗng, `stderr.txt` = Python traceback
- Sẽ thấy `Log:` line trong test output

→ Không thấy `Log:` → thiên về Hypothesis #1

---

### Hypothesis #3 — Thứ tự cạnh MST

Không phải vấn đề này — Kruskal sort theo weight cho ra đúng thứ tự, và `matches()` dùng Jackson JSON structural comparison.

---

## 4. Kế hoạch sửa v2 (tuân thủ CLAUDE.md: Simplicity First + Surgical Changes)

### Step 1 — Diagnose bằng curl (không cần code change)

```powershell
# Login lấy token
$response = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" `
  -Method POST -ContentType "application/json" `
  -Body '{"username":"demo","password":"demo123"}'
$token = $response.token

# Gọi run-tests API với code đơn giản nhất
Invoke-RestMethod -Uri "http://localhost:8080/api/contributor/algorithms/14/run-tests" `
  -Method POST -Headers @{Authorization="Bearer $token"} `
  -ContentType "application/json" `
  -Body '{
    "testCases": [{"input": "{\"x\":1}", "expectedOutput": "{\"x\":1}"}],
    "sourceCode": "import json,sys\nprint(sys.stdin.read().strip())",
    "language": "PYTHON"
  }' | ConvertTo-Json -Depth 10
```

**Đọc kết quả:**
- `results[0].actualOutput = ""` và `results[0].log = ""` → **Hypothesis #1 đúng** → làm Fix #2
- `results[0].log` có traceback → **Hypothesis #2** → xem lỗi cụ thể

---

### Fix #2 — Sửa Windows path trong CodeExecutionService (P0)

**File:** `src/main/java/com/graphapp/service/execution/CodeExecutionService.java`

**Thêm 1 method, sửa 1 dòng:**

```java
// Thêm method vào class CodeExecutionService
private static String toDockerMountPath(Path path) {
    String abs = path.toAbsolutePath().toString();
    // Convert Windows path: C:\Users\... → /c/Users/...
    if (abs.length() >= 2 && abs.charAt(1) == ':') {
        char drive = Character.toLowerCase(abs.charAt(0));
        String rest = abs.substring(2).replace('\\', '/');
        return "/" + drive + rest;
    }
    return abs; // Unix path: không thay đổi
}
```

```java
// Thay dòng 58 trong execute():
// TRƯỚC:
"-v", workDir.toAbsolutePath().toString() + ":/code",

// SAU:
"-v", toDockerMountPath(workDir) + ":/code",
```

**Verify:** Restart backend → chạy lại curl test → `actualOutput` có giá trị.

---

### Fix #3 — Frontend hint khi cả output lẫn log đều rỗng (P1)

**File:** `frontend/src/pages/Contributor/AlgorithmEditor.jsx` — lines 368-382

```jsx
// Thêm vào cuối block hiển thị failed test, sau phần result.log
{result && !result.passed && !result.actualOutput && !result.log && (
  <p className="mt-1 text-xs text-gray-400 italic">
    No output and no error log — sandbox may have a volume mount issue.
    Check Docker is running and images are built:
    <code className="ml-1">docker compose --profile sandbox build</code>
  </p>
)}
```

---

## 5. Mẫu điền form — v2

### 5.1 Algorithm Info

| Trường | Giá trị |
|---|---|
| Algorithm Name | `MST / Kruskal (Python)` |
| Category | `Minimum Spanning Tree` |
| Description | `Kruskal algorithm using Union-Find with path compression` |
| Time Complexity | `O(E log E)` |
| Space Complexity | `O(V)` |
| Supported Graph Types | Tick **UNDIRECTED** (bỏ tick DIRECTED) |
| Language (dropdown) | **Python** |

---

### 5.2 Python Code — dán vào Monaco Editor

Code này có `try/except` để output lỗi dưới dạng JSON thay vì crash silent:

```python
import json
import sys

def find(parent, x):
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x

def kruskal(n, edges):
    parent = list(range(n))
    edges.sort(key=lambda e: e[2])
    mst = []
    for u, v, w in edges:
        pu, pv = find(parent, u), find(parent, v)
        if pu != pv:
            parent[pu] = pv
            mst.append([u, v, w])
    return mst

try:
    data = json.loads(sys.stdin.read())
    result = kruskal(data["vertexCount"], data["edges"])
    print(json.dumps({"mst": result}))
except Exception as e:
    import traceback
    print(json.dumps({"error": str(e), "trace": traceback.format_exc()}))
```

---

### 5.3 Test Case #1 — 4 đỉnh

**Input:**
```json
{"vertexCount": 4, "edges": [[0, 1, 1], [0, 2, 4], [1, 2, 2], [1, 3, 5], [2, 3, 1]]}
```

**Expected Output:**
```json
{"mst": [[0, 1, 1], [2, 3, 1], [1, 2, 2]]}
```

---

### 5.4 Test Case #2 — 3 đỉnh (minimal)

**Input:**
```json
{"vertexCount": 3, "edges": [[0, 1, 10], [0, 2, 6], [1, 2, 5]]}
```

**Expected Output:**
```json
{"mst": [[1, 2, 5], [0, 2, 6]]}
```

---

## 6. Thứ tự thực hiện (Goal-Driven)

| Step | Action | Verify |
|---|---|---|
| 1 | Chạy curl (Step 1 chẩn đoán) | Xem raw response |
| 2 | Nếu `actualOutput=""` và `log=""` → Apply Fix #2 | Restart backend |
| 3 | Test lại curl đơn giản | `actualOutput` có giá trị |
| 4 | Điền form theo mẫu 5.2 + 5.3, nhấn Run Tests | Test pass |
| 5 | Apply Fix #3 (frontend hint) | Merge vào codebase |

---

## 7. Thứ tự ưu tiên

| Priority | Action | File |
|---|---|---|
| P1 (UX critical) | Hiển thị `result.log` / error hint rõ ràng | `AlgorithmEditor.jsx` |
| P2 (UX improvement) | Thêm format guide cho input/output | `AlgorithmEditor.jsx` |
| P3 (Nice to have) | Validate JSON client-side trước khi run | `AlgorithmEditor.jsx` |
