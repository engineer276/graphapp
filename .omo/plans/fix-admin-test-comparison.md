# Fix Admin Test Comparison

## Problem
Admin review page (`AlgorithmReviewDetail.jsx`) fails test cases that pass in the Contributor editor (`AlgorithmEditor.jsx`). Root cause: two different comparison logics.

| | Contributor (`TestCaseRunner`) | Admin (`AdminDashboardServiceImpl`) |
|---|---|---|
| **Comparison** | JSON-aware: `actualNode.equals(expectedNode)` | Simple string: `actual.equals(expected.trim())` |
| **Fallback** | `normalize(actual).equals(normalize(expected))` | None |
| **Execution engine** | `CodeExecutionService` | `SandboxExecutionEngine` |

**Example fail:** Output `{"A":0,"B":1,"C":3}\n` vs expected `{"A":0,"B":1,"C":3}` — Contributor passes (JSON parse), Admin fails (string compare with trailing newline).

---

## Fix: Extract shared comparison utility

### Step 1: Create `ComparisonUtils.java`

**File:** `src/main/java/com/graphapp/util/ComparisonUtils.java`

```java
package com.graphapp.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class ComparisonUtils {

    private ComparisonUtils() {}

    /**
     * JSON-aware comparison with normalized string fallback.
     * Reused by both TestCaseRunner and AdminDashboardServiceImpl.
     */
    public static boolean matches(String actual, String expected) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode actualNode = mapper.readTree(actual);
            JsonNode expectedNode = mapper.readTree(expected);
            return actualNode.equals(expectedNode);
        } catch (Exception e) {
            return normalize(actual).equals(normalize(expected));
        }
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
```

### Step 2: Update `AdminDashboardServiceImpl.java`

**File:** `src/main/java/com/graphapp/service/AdminDashboardServiceImpl.java:92`

**Before:**
```java
boolean passed = sandboxResult.isSuccess() && actual.equals(expected.trim());
```

**After:**
```java
boolean passed = sandboxResult.isSuccess() && ComparisonUtils.matches(actual, expected);
```

Add import: `import com.graphapp.util.ComparisonUtils;`

### Step 3: Update `TestCaseRunner.java` (delegate to shared utility)

**File:** `src/main/java/com/graphapp/service/execution/TestCaseRunner.java:28-42`

**Replace `matches()` and `normalize()` methods with delegation:**
```java
private boolean matches(String actual, String expected) {
    return ComparisonUtils.matches(actual, expected);
}
```

Remove the `normalize()` method (now in utility). Add import: `import com.graphapp.util.ComparisonUtils;`

---

## Scope

**IN:**
- New file: `ComparisonUtils.java` — shared comparison logic
- Edit: `AdminDashboardServiceImpl.java` line 92 — use `ComparisonUtils.matches()`
- Edit: `TestCaseRunner.java` lines 28-42 — delegate to `ComparisonUtils.matches()`

**OUT:**
- No changes to test data, TestCase model, execution engines, or contributor frontend
- No changes to sourceCode/processingLogic storage

---

## Verification

1. `mvn test` — existing tests pass
2. Manual: Submit algorithm as contributor → run tests (pass) → submit → admin review → run tests → should also pass
3. Edge cases covered by `ComparisonUtils`: JSON formatting differences, trailing whitespace, whitespace normalization
