# Fix: Approved Algorithm Not Appearing in Run Algorithm Page

## Problem
Admin đã approve thuật toán nhưng trên giao diện Run Algorithm (User) không hiển thị thuật toán đó ngoài các builtin algorithms có sẵn.

## Root Cause Analysis

### Code flow review

**Backend** (`AlgorithmController.getAvailableAlgorithms()`):
1. Lấy builtins từ `BuiltinAlgorithmRegistry` (hardcoded, luôn đúng)
2. Query `algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED)`
3. Lọc thêm `def.getSource() != AlgorithmSource.CONTRIBUTED` → skip nếu không phải CONTRIBUTED
4. Thêm vào result list

**Frontend** (`AlgorithmPanel.jsx` → `useAlgorithmCompatibility.js`):
1. Gọi `GET /user/algorithms/available`
2. Group by `category`, render `AlgorithmCategorySection`

### Code logic is correct — exception swallowing is the bug

`AlgorithmController.getAvailableAlgorithms()` wraps the ENTIRE contributed loop in a single try-catch:

```java
try {
    List<AlgorithmDefinition> contributed = algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED);
    for (AlgorithmDefinition def : contributed) {
        // ... process each algorithm
        result.add(item);
    }
} catch (Exception e) {
    log.warn("Could not fetch contributed algorithms from DB...");
}
```

**If ANY contributed algorithm has malformed JSON** in `testCases`, `inputParameters`, `supportedGraphTypes`, or `visualizationConfig` columns (all `@JdbcTypeCode(SqlTypes.JSON)`), Hibernate throws during entity deserialization. The catch block silently drops the **entire contributed list** — including all approved algorithms, not just the bad one.

This explains why:
- The admin page works (it loads entities individually by ID, not as a list)
- The user page fails (it loads all entities in one query, one bad row kills all)

### Secondary concern

The `AlgorithmCategorySection` component doesn't filter, but if `algo.category` is `null`, it creates a `"null"` key group — still renders but looks wrong.

---

## Fix Plan

### Step 1: Fix exception handling in `AlgorithmController.getAvailableAlgorithms()`

**File:** `src/main/java/com/graphapp/controller/AlgorithmController.java`

Move try-catch INSIDE the loop so each algorithm is processed independently. One bad entity shouldn't prevent others from appearing.

**Before:**
```java
try {
    List<AlgorithmDefinition> contributed = algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED);
    for (AlgorithmDefinition def : contributed) {
        if (def.getSource() != AlgorithmSource.CONTRIBUTED) {
            continue;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        // ... build item
        result.add(item);
    }
} catch (Exception e) {
    log.warn("Could not fetch contributed algorithms from DB, returning built-ins only: {}", e.getMessage());
}
```

**After:**
```java
try {
    List<AlgorithmDefinition> contributed = algorithmDefinitionRepository.findByStatus(ApprovalStatus.APPROVED);
    for (AlgorithmDefinition def : contributed) {
        try {
            if (def.getSource() != AlgorithmSource.CONTRIBUTED) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            // ... build item (same as before)
            result.add(item);
        } catch (Exception e) {
            log.warn("Skipping contributed algorithm '{}' (id={}): {}", def.getName(), def.getId(), e.getMessage());
        }
    }
} catch (Exception e) {
    log.warn("Could not fetch contributed algorithms list from DB: {}", e.getMessage());
}
```

**Why:** Each algorithm is now independent. A malformed JSON column in one algorithm won't prevent others from appearing. The log message identifies which specific algorithm failed.

### Step 2: Add null-category fallback in `AlgorithmPanel.jsx`

**File:** `frontend/src/components/AlgorithmPanel.jsx`

In the `grouped` reduce, fallback to `"OTHER"` if `category` is null/undefined:

**Before:**
```javascript
const grouped = algorithms.reduce((acc, algo) => {
    const cat = algo.category;
    if (!acc[cat]) acc[cat] = [];
    acc[cat].push(algo);
    return acc;
}, {});
```

**After:**
```javascript
const grouped = algorithms.reduce((acc, algo) => {
    const cat = algo.category || 'OTHER';
    if (!acc[cat]) acc[cat] = [];
    acc[cat].push(algo);
    return acc;
}, {});
```

**Why:** Prevents contributed algorithms with null category from being grouped under `"null"` key.

---

## Scope

**IN:**
- `AlgorithmController.java`: Inner try-catch per algorithm + better logging
- `AlgorithmPanel.jsx`: Null-category fallback to "OTHER"

**OUT:**
- No changes to entity model, repository queries, or admin flow
- No changes to `BuiltinAlgorithmRegistry` or builtin algorithm list
- No changes to `TestCaseRunner` or execution logic

## Verification

1. `mvn test` — existing tests pass
2. Approve a contributed algorithm as admin → open Run Algorithm page as user → algorithm should appear
3. Introduce a malformed JSON in a contributed algorithm's `testCases` column → only that algorithm should be skipped, others still appear
4. Check backend logs for the specific warning message identifying the failed algorithm
