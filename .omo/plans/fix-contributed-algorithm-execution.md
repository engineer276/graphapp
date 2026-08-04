# Fix: Contributed Algorithm Execution — "Unknown algorithm type"

## Problem
1. Run Algorithm page hiển thị danh sách thuật toán nhưng thuật toán contributed đã approve không chạy được — báo lỗi "Unknown algorithm type"
2. Backend có sẵn `POST /user/algorithms/execute` endpoint + `AlgorithmExecutionDispatcher` xử lý contributed algorithms, nhưng frontend không gọi endpoint này

## Root Cause

### 2 missing links in the chain

**Link 1 — Backend doesn't expose algorithm ID in available list**

`AlgorithmController.getAvailableAlgorithms()` builds each item with `slug`, `name`, `category`, etc. nhưng **KHÔNG include `id`** (DB primary key). Without `id`, frontend không thể gọi `/execute` endpoint (cần `algorithmId`).

**Link 2 — Frontend switch statement only handles builtin slugs**

`graphStore.js:runAlgorithm()` có `switch(algorithmType)` với hardcoded cases cho 13 builtin slugs. `default` case throw `new Error('Unknown algorithm type')`. Không có code path nào gọi `POST /user/algorithms/execute`.

The backend `AlgorithmExecutionDispatcher.execute()` đã sẵn sàng:
```java
if (definition.getSource() == AlgorithmSource.BUILTIN) {
    return executeBuiltin(definition, request);  // switch on builtinServiceName
}
return executeContributed(definition, request.getGraphId());  // runs code via CodeExecutionService
```

Nhưng frontend không bao giờ gọi được vì thiếu ID và缺少 execute API method.

---

## Fix Plan (4 files)

### Step 1: Backend — Add `id` to available algorithms response

**File:** `src/main/java/com/graphapp/controller/AlgorithmController.java` (~line 138)

Trong vòng loop contributed, thêm `id` vào item:

```java
// After: item.put("slug", slug);
item.put("id", def.getId());  // ← ADD THIS
```

**Why:** Frontend cần algorithm ID để gọi `POST /user/algorithms/execute`.

### Step 2: Frontend — Add `execute` method to `algorithmAPI`

**File:** `frontend/src/services/api.js` (~line 59)

Thêm vào `algorithmAPI` object:

```javascript
execute: (data) => api.post('/user/algorithms/execute', data),
```

**Why:** API service cần method gọi backend execute endpoint.

### Step 3: Frontend — Update `runAlgorithm()` to handle contributed algorithms

**File:** `frontend/src/store/graphStore.js` (~line 93)

Thay đổi `runAlgorithm` để chấp nhận algorithm object thay vì chỉ slug, và thêm default case cho contributed:

```javascript
runAlgorithm: async (algorithm, params) => {
    // ... existing setup code ...

    switch (algorithm.slug) {
      // ... all existing builtin cases (unchanged) ...
      default:
        // Contributed algorithm — use /execute endpoint
        response = await algorithmAPI.execute({
          algorithmId: algorithm.id,
          graphId: params.graphId,
          sourceVertex: params.sourceVertex,
          targetVertex: params.targetVertex,
          parameters: params.parameters,
        });
        break;
    }
    // ... rest unchanged ...
}
```

**Why:** Switch statement now falls through to `/execute` for any non-builtin algorithm. Backend handles the routing.

### Step 4: Frontend — Pass full algorithm object to `runAlgorithm()`

**File:** `frontend/src/components/AlgorithmPanel.jsx` (~line 66)

```javascript
// Before:
await runAlgorithm(currentAlgo.slug, params);

// After:
await runAlgorithm(currentAlgo, params);
```

**Why:** `runAlgorithm` now expects the full algorithm object (has `id` and `slug`) instead of just slug string.

---

## Scope

**IN:**
- `AlgorithmController.java`: Add `id` to contributed algorithm items
- `api.js`: Add `execute` method
- `graphStore.js`: Update `runAlgorithm` signature + default case
- `AlgorithmPanel.jsx`: Pass `currentAlgo` instead of `currentAlgo.slug`

**OUT:**
- No changes to `AlgorithmExecutionDispatcher` (already correct)
- No changes to `AlgorithmDefinition` entity or repository
- No changes to builtin algorithm endpoints
- No changes to admin/contributor flows

## Verification

1. `mvn test` — existing tests pass
2. `npm run lint` — no new warnings
3. Approve a contributed algorithm → open Run Algorithm page → algorithm appears in list
4. Select contributed algorithm → click Run Algorithm → executes via `/execute` endpoint → returns result
5. All builtin algorithms still work (switch cases unchanged)
6. If contributed algorithm has no sourceCode → backend returns clear error message
