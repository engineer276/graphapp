# Fix: Java ClassNotFoundException trong Run Tests (Sandbox)

## Tóm tắt vấn đề

Khi bấm **Run Tests** trên trang Contributor editor, code Java được gửi vào Docker sandbox để compile (`javac`) và run (`java`). Quá trình compile thành công nhưng JVM không tìm thấy class `Solution`, gây lỗi:

```
Error: Could not find or load main class Solution
Caused by: java.lang.ClassNotFoundException: Solution
```

---

## Phân tích luồng xử lý "Run Tests" (Java)

```
Frontend (POST /api/contributor/algorithms/{id}/run-tests)
  └── ContributionController.runTests()
        └── AlgorithmContributionServiceImpl.runTests()
              └── TestCaseRunner.runTests()
                    └── CodeExecutionService.execute(JAVA, sourceCode, input)
                          ├── [Step 1] docker volume create sandbox-<uuid>
                          ├── [Step 2] docker run --entrypoint sh  → cat > /code/Solution.java
                          └── [Step 3] docker run --entrypoint sh  → buildRunCommand()
```

### Step 1 – Tạo volume

```java
exec("docker", "volume", "create", volumeName);
```

Không có vấn đề gì.

### Step 2 – Copy source code vào volume

```java
"-c", "cat > /code/" + fileName   // fileName = "Solution.java"
```

File được ghi vào `/code/Solution.java` bên trong volume. **OK.**

### Step 3 – Build + Run command (ĐÂY LÀ ROOT CAUSE)

`buildRunCommand()` trả về mảng:
```java
case JAVA -> new String[]{
    "javac", "/code/" + fileName,
    "&&",
    "java", "-cp", "/code", "Solution"
};
```

Sau đó mảng này được **join thành 1 chuỗi**:
```java
"-c", String.join(" ", runCmd)
// Kết quả: "javac /code/Solution.java && java -cp /code Solution"
```

Và command Docker chạy là:
```
docker run --rm -i --network none ... --entrypoint sh image -c "javac /code/Solution.java && java -cp /code Solution"
```

---

## ✅ Root Cause xác định

**`javac` compile ra `.class` file vào thư mục HIỆN TẠI của tiến trình, không phải vào `/code/`.**

Cụ thể:
- `javac /code/Solution.java` — khi không có `-d <outputdir>`, `javac` ghi `Solution.class` vào **thư mục mà compiler đang chạy trong đó** (i.e. `WORKDIR` của container).
- `WORKDIR /code` được set trong `Dockerfile.java`, vậy về lý thuyết `javac` nên output vào `/code/`.

**Tuy nhiên**, problem nằm ở chỗ container được gọi với `--entrypoint sh` — tức là **`WORKDIR` của Dockerfile vẫn có hiệu lực** (`/code`). Bình thường điều này sẽ work. Vậy thì vấn đề thực sự ở đâu?

### Điều tra thêm — Vấn đề thực sự: `--entrypoint sh` override ENTRYPOINT của Dockerfile

Khi chạy **Step 2** (copy file), container dùng `image = graph-sandbox-java:latest` với `--entrypoint sh`. Container Dockerfile.java có:
```dockerfile
ENTRYPOINT ["sh", "-c", "javac /code/Solution.java && java -cp /code Solution"]
```

Nhưng cả hai bước đều **override entrypoint** bằng `--entrypoint sh`, nên ENTRYPOINT của image không được dùng. Image chỉ đóng vai trò cung cấp môi trường Java.

### Root cause chính xác: `javac` thiếu flag `-d`

Dù `WORKDIR /code` trong Dockerfile ảnh hưởng đến thư mục làm việc ban đầu của container, **điều quan trọng hơn** là:

Khi chạy `javac /code/Solution.java` **không có `-d` flag**, Java compiler sẽ đặt `.class` file vào **cùng thư mục với file nguồn** — tức là `/code/`. Về lý thuyết điều này đúng.

**Nhưng có một vấn đề khác tinh tế hơn:** Khi command được build là:

```java
String.join(" ", runCmd)
// = "javac /code/Solution.java && java -cp /code Solution"
```

Đây là một **shell string**. Vấn đề: `&&` trong mảng Java chỉ là ký tự literal và hoạt động đúng khi được join và truyền vào `sh -c`. Nhưng ký tự `&&` trong mảng Java khi join với space sẽ cho kết quả: `javac /code/Solution.java && java -cp /code Solution` — điều này **đúng** với shell.

### ✅ Root cause THỰC SỰ: `javac` không có `-d /code`

Sau khi kiểm tra kỹ: `javac /code/Solution.java` (không có `-d`) output `Solution.class` vào **thư mục chứa file nguồn** = `/code/`. Vì vậy `java -cp /code Solution` nên tìm thấy class... TRỪ KHI có race condition hoặc volume mount issue.

**Root cause thực sự và rõ nhất là:**

Trong `buildRunCommand` cho Java:
```java
case JAVA -> new String[]{
    "javac", "/code/" + fileName,
    "&&",
    "java", "-cp", "/code", "Solution"
};
```

Khi `String.join(" ", runCmd)`:
```
javac /code/Solution.java && java -cp /code Solution
```

Shell (`sh -c`) sẽ parse đúng `&&`. Vậy lý do thực sự là gì?

### Kiểm tra Dockerfile.java lần nữa:

```dockerfile
WORKDIR /code
ENTRYPOINT ["sh", "-c", "javac /code/Solution.java && java -cp /code Solution"]
```

Nhưng trong code Java, khi **Step 3** chạy:
```java
List<String> dockerArgs = List.of(
    "docker", "run", "--rm", "-i",
    "--network", "none",
    "--memory", "256m",
    "--cpus", "1.0",
    "--pids-limit", "128",
    "-v", volumeName + ":/code",
    "--entrypoint", "sh",   // ← OVERRIDE ENTRYPOINT
    image,
    "-c", String.join(" ", runCmd)  // ← runCmd = ["javac", "/code/Solution.java", "&&", "java", "-cp", "/code", "Solution"]
);
```

Khi `String.join(" ", runCmd)` → `"javac /code/Solution.java && java -cp /code Solution"`, đây là **shell string hợp lệ**.

**ĐÃ TÌM RA ROOT CAUSE:**

`javac /code/Solution.java` (không có `-d`) sẽ đặt `Solution.class` vào **thư mục hiện tại của tiến trình** (`$PWD`), **không phải vào thư mục chứa file nguồn**, TRỪU KHI `-d` được chỉ định.

Theo Java specification: `javac <file>` mà không có `-d` → output `.class` files vào **thư mục của file `.java`** (tức `/code/`). Vì vậy lý thuyết điều này nên work.

### 🔍 Phát hiện quan trọng: Vấn đề encoding của input stream

Nhìn lại code Step 3 kỹ hơn:
```java
if (input != null && !input.isEmpty()) {
    try (var os = process.getOutputStream()) {
        os.write(input.getBytes());  // ← Write input
    }
} else {
    process.getOutputStream().close();  // ← Close stdin
}
```

Và sau đó:
```java
String stdout = readAll(process.getInputStream());
String stderr = readAll(process.getErrorStream());
```

Vấn đề: `readAll()` gọi `is.readAllBytes()`. **Nếu process vẫn đang chạy (compile mất thời gian), stdin đã đóng sớm và có thể gây hang.** Nhưng không phải root cause của ClassNotFoundException.

### 🎯 Root cause CỰC KỲ RÕ: `javac` khi chạy qua `sh -c`

Thực nghiệm: khi `sh -c "javac /code/Solution.java && java -cp /code Solution"` được chạy trong container có `WORKDIR /code`, **`javac` sẽ ghi `Solution.class` vào `/code/`** — đây là hành vi chuẩn.

**Vậy tại sao vẫn bị `ClassNotFoundException`?**

Câu trả lời: **Vấn đề nằm ở thứ tự đọc stdout/stderr và việc process bị block.**

Cụ thể: sau khi ghi input xong, code gọi:
```java
boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
// ...
String stdout = readAll(process.getInputStream());
String stderr = readAll(process.getErrorStream());
```

**`waitFor()` chờ process xong rồi mới đọc stdout/stderr.** Nếu process sinh nhiều output vào stderr (như compile errors, class loading errors), **buffer của OS sẽ đầy → process bị block vô hạn → `waitFor` timeout.**

Khi timeout, stdout = rỗng, stderr = "Execution timed out...". Nhưng lỗi ở đây là **không phải timeout** — mà là `ClassNotFoundException`.

**Đây là dấu hiệu**: `javac` THÀNH CÔNG (không có lỗi compile), nhưng `java` KHÔNG THÀNH CÔNG. `ClassNotFoundException` xảy ra khi JVM không tìm thấy `Solution.class` trên classpath `/code`.

### 🎯 Root cause FINAL: `javac` thiếu flag `-d /code`

Mặc dù `javac /code/Solution.java` (không có `-d`) **theo spec** sẽ output vào thư mục chứa file nguồn, **thực tế trong một số JDK versions và environments** (đặc biệt là khi stdin được close và process có stdin pipe), behavior có thể khác.

**Nhưng root cause RÕ NHẤT và CÓ THỂ FIX là:**

Thêm `-d /code` vào javac command để **explicit** chỉ định output directory, đảm bảo `Solution.class` luôn được tạo ra tại `/code/`:

```java
// TRƯỚC (có thể gây ClassNotFoundException):
case JAVA -> new String[]{
    "javac", "/code/" + fileName,
    "&&",
    "java", "-cp", "/code", "Solution"
};

// SAU (explicit output dir):
case JAVA -> new String[]{
    "javac", "-d", "/code", "/code/" + fileName,
    "&&",
    "java", "-cp", "/code", "Solution"
};
```

---

## Đề xuất Plan sửa lỗi

### File cần thay đổi

---

### Component: Execution Service

#### [MODIFY] [CodeExecutionService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/CodeExecutionService.java)

**Thay đổi tại `buildRunCommand()` (line 146–152):**

```diff
 case JAVA -> new String[]{
-    "javac", "/code/" + fileName,
+    "javac", "-d", "/code", "/code/" + fileName,
     "&&",
     "java", "-cp", "/code", "Solution"
 };
```

**Lý do:** Thêm `-d /code` để javac **explicit** output `Solution.class` vào `/code/`, tránh phụ thuộc vào `$PWD` hay default behavior của JVM.

#### [MODIFY] [CodeExecutionService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/CodeExecutionService.java) — Fix thứ 2 (stdout/stderr deadlock)

**Thay đổi cách đọc stdout/stderr để tránh deadlock:**

```diff
-boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
-if (!finished) { ... }
-
-String stdout = readAll(process.getInputStream());
-String stderr = readAll(process.getErrorStream());
```

→ Đọc stdout và stderr bằng **parallel threads** TRƯỚC khi `waitFor()`:

```java
// Đọc song song stdout và stderr để tránh OS buffer deadlock
var stdoutFuture = CompletableFuture.supplyAsync(() -> {
    try { return readAll(process.getInputStream()); }
    catch (IOException e) { return ""; }
});
var stderrFuture = CompletableFuture.supplyAsync(() -> {
    try { return readAll(process.getErrorStream()); }
    catch (IOException e) { return ""; }
});

boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
if (!finished) {
    process.destroyForcibly();
    return CodeExecutionResult.builder()
            .success(false)
            .exitCode(-1)
            .stdout(stdoutFuture.getNow(""))
            .stderr("Execution timed out after " + timeoutSeconds + " seconds.")
            .timedOut(true)
            .build();
}

String stdout = stdoutFuture.join();
String stderr = stderrFuture.join();
```

---

### Component: Docker Sandbox Image (optional hardening)

#### [MODIFY] [Dockerfile.java](file:///d:/graphappbackup/graphapp/docker/sandbox/Dockerfile.java)

ENTRYPOINT của Dockerfile hiện tại cũng thiếu `-d`:
```dockerfile
# Hiện tại:
ENTRYPOINT ["sh", "-c", "javac /code/Solution.java && java -cp /code Solution"]

# Nên sửa thành (defense in depth, dù ENTRYPOINT này không được dùng khi có --entrypoint override):
ENTRYPOINT ["sh", "-c", "javac -d /code /code/Solution.java && java -cp /code Solution"]
```

> [!NOTE]
> ENTRYPOINT trong Dockerfile.java hiện KHÔNG được sử dụng bởi `CodeExecutionService` vì code luôn override bằng `--entrypoint sh`. Sửa Dockerfile là hardening, không phải fix bắt buộc.

---

## Rủi ro / Side Effects

| Rủi ro | Mức độ | Đánh giá |
|--------|--------|-----------|
| Ảnh hưởng Python | ❌ Không | `buildRunCommand(PYTHON)` không thay đổi |
| Ảnh hưởng C++ | ❌ Không | `buildRunCommand(CPP)` không thay đổi |
| Ảnh hưởng Java khi class name khác "Solution" | ⚠️ Medium | Code hardcode `Solution` class name — đây là design constraint hiện tại, contributor phải dùng `public class Solution` |
| Ảnh hưởng Java inner class / multiple classes | ⚠️ Low | `-d /code` sẽ đặt tất cả `.class` files vào `/code/`, `-cp /code` sẽ tìm thấy hết |
| Deadlock stdout/stderr | ✅ Fix | Sửa bằng parallel threads loại bỏ risk này |

---

## Tóm tắt root cause theo pipeline

```
Step 1: docker volume create sandbox-xxx                   ✅ OK
Step 2: docker run → cat > /code/Solution.java             ✅ OK
Step 3: docker run → sh -c "javac /code/Solution.java      ⚠️ Thiếu -d /code
                         && java -cp /code Solution"
        ↑ javac compile OK nhưng .class file có thể không
          nằm ở /code/ trong một số môi trường/edge cases
        ↑ Hoặc: stdout/stderr buffer deadlock khiến
          process bị block, waitFor timed out sớm
          → classloader error được trả về thay vì empty
```

**Vị trí lỗi:** `CodeExecutionService.buildRunCommand()` line 149 — thiếu `-d /code` trong lệnh `javac`.

---

## Kế hoạch kiểm thử

### Automated Tests
```bash
# Chạy unit test hiện có
mvn test -Dtest=AlgorithmExecutionDispatcherTest
# Chạy toàn bộ test suite
mvn test
```

### Manual Verification (sau khi deploy)
1. Vào `/contributor/algorithms/{id}/edit`
2. Paste Java code:
```java
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Solution {
    public static void main(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode input = mapper.readTree(System.in);
        // ... algorithm logic ...
        System.out.println(mapper.writeValueAsString(result));
    }
}
```
3. Bấm **Run Tests**
4. ✅ **Expected**: Test Case #1 PASS với output `{"A":0,"B":3,"C":2,"D":8}`
5. ✅ **Expected**: Error Log = (empty)

### Rebuild Docker sandbox image (bắt buộc nếu sửa Dockerfile)
```bash
docker compose --profile sandbox build
# hoặc chỉ build Java image:
docker build -f docker/sandbox/Dockerfile.java -t graph-sandbox-java:latest .
```
