# Fix Category Sync + 403 Forbidden for Contributed Algorithms

## Problem

Two bugs after implementing fix-contributed-algorithm-execution:

### Bug 1: Category Mismatch
- **Contributor form** (`AlgorithmEditor.jsx`) sends `category: "Shortest Path"` (human-readable)
- **Built-in algorithms** use `category: "SHORTEST_PATH"` (enum-style)
- **AlgorithmPanel.jsx** groups by `algo.category` raw → creates DUPLICATE sections: "SHORTEST_PATH" (builtins) and "Shortest Path" (contributed)

### Bug 2: 403 Forbidden
- `AlgorithmController` class-level `@PreAuthorize("hasRole('USER')")`
- `/execute` endpoint at `POST /api/user/algorithms/execute`
- SecurityConfig: `/api/user/**` → `hasRole("USER")`
- **User only has 1 role** (USER or CONTRIBUTOR, mutually exclusive)
- If user is CONTRIBUTOR → 403 when calling `/execute`

## Decisions (Grilled)

1. **Category fix**: Option C — Normalize BOTH backend (convert on save) AND backend (normalize on read for existing data). Frontend stays unchanged.
2. **Category conversion**: `category.toUpperCase().replace(" ", "_")` — 1-line conversion, covers all 9 categories.
3. **403 fix**: Option A — Add `hasAnyRole("USER", "CONTRIBUTOR")` for `/api/user/algorithms/execute` specifically, placed BEFORE broad `/api/user/**` rule.

## Changes

### 1. `src/main/java/com/graphapp/config/SecurityConfig.java`
Add specific rule BEFORE broad rule (line ~59):
```java
.requestMatchers("/api/user/algorithms/execute").hasAnyRole("USER", "CONTRIBUTOR")
.requestMatchers("/api/user/**").hasRole("USER")
```

### 2. `src/main/java/com/graphapp/controller/AlgorithmController.java`
**2a.** Add method-level annotation on `executeAlgorithm()` (line ~296):
```java
@PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR')")
```
This overrides class-level `@PreAuthorize("hasRole('USER')")`.

**2b.** In `getAvailableAlgorithms()` (line 226), normalize existing DB data on read:
```java
String normalizedCategory = def.getCategory().toUpperCase().replace(" ", "_");
item.put("category", normalizedCategory);
```

### 3. `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java`
In `toEntity()` (line 261), normalize category on write:
```java
.category(request.getCategory().toUpperCase().replace(" ", "_"))
```

### 4. `frontend/src/pages/Contributor/AlgorithmEditor.jsx`
Add reverse map for edit form — convert enum-style back to human-readable when loading existing algorithm:
```javascript
const CATEGORY_REVERSE_MAP = Object.fromEntries(
  CATEGORIES.map(c => [c.toUpperCase().replace(/ /g, '_'), c])
);
```
When populating form for edit, use `CATEGORY_REVERSE_MAP[dbCategory] || dbCategory`.

## Verification
1. `mvn test` — existing tests pass
2. Submit new algorithm via Contributor form with category "Shortest Path" → verify DB stores "SHORTEST_PATH"
3. Run Algorithm page → contributed algorithm appears under "Shortest Path" section alongside builtins (same group)
4. Login as CONTRIBUTOR role → run contributed algorithm → no 403 error
5. Login as USER role → run any algorithm → still works
6. Edit existing algorithm → form populates with correct human-readable category (not "SHORTEST_PATH")

## Skipped
- No DB migration for existing data — `getAvailableAlgorithms()` normalizes on read
- No enum class creation — simple string conversion sufficient for 9 categories
- No new test cases — fix is trivial (string conversion + annotation), manual verification sufficient
- No category validation at backend — frontend dropdown limits input to 9 known categories

## TODOs

- [x] T1 SecurityConfig: add specific `/api/user/algorithms/execute` hasAnyRole(USER,CONTRIBUTOR) rule BEFORE broad `/api/user/**` rule
- [x] T2 AlgorithmController: method-level @PreAuthorize(hasAnyRole USER,CONTRIBUTOR) on executeAlgorithm + read-side category normalization in getAvailableAlgorithms
- [x] T3 AlgorithmContributionServiceImpl.toEntity: normalize category on write
- [x] T4 AlgorithmEditor.jsx: CATEGORY_REVERSE_MAP for edit-form population

## Final Verification Wave

- [x] F1 mvn test passes (existing tests)
- [x] F2 DB stores SHORTEST_PATH on submit with category "Shortest Path"
- [x] F3 Algorithm page groups contributed under same section as builtins
- [x] F4 CONTRIBUTOR role can execute algorithm (no 403)
- [x] F5 USER role can still execute any algorithm
- [x] F6 Edit form populates human-readable category

