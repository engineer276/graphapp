# Verification Report: fix-category-sync-and-403

**Date:** 2026-08-04 13:10 UTC+7
**Verifier:** Automated verification session
**Claim source:** `.omo/notepads/fix-category-sync-and-403/learnings.md`

---

## Overall Verdict: ⚠️ PASS with findings

All code changes verified present and correct. Tests pass. Frontend builds clean. One REAL finding: MST category mismatch (V6).

---

## V1 Static Review — Code Changes

### Change 1: SecurityConfig.java — `.requestMatchers` ordering
**Status: PASS ✅**
- File: `src/main/java/com/graphapp/config/SecurityConfig.java`
- Line 60: `.requestMatchers("/api/user/algorithms/execute").hasAnyRole("USER", "CONTRIBUTOR")`
- Line 61: `.requestMatchers("/api/user/**").hasRole("USER")`
- Evidence: `git diff HEAD` shows the exact insertion. Specific rule BEFORE broad rule — Spring Security first-match-wins ordering confirmed.

### Change 2a: AlgorithmController.java — `@PreAuthorize` on executeAlgorithm
**Status: PASS ✅**
- File: `src/main/java/com/graphapp/controller/AlgorithmController.java`
- Line 299: `@PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR')")` on `executeAlgorithm()` method
- Line 24 (class-level): `@PreAuthorize("hasRole('USER')")` — method-level overrides class-level.
- Evidence: `git diff HEAD` + direct file read confirmed.

### Change 2b: AlgorithmController.java — Read-side category normalization
**Status: PASS ✅**
- File: `src/main/java/com/graphapp/controller/AlgorithmController.java`
- Line 227: `String normalizedCategory = def.getCategory() == null ? "OTHER" : def.getCategory().toUpperCase().replace(" ", "_");`
- Evidence: `git diff HEAD` confirmed. Null-safe, handles empty categories via "OTHER" fallback.

### Change 3: AlgorithmContributionServiceImpl.java — Write-side normalization in toEntity()
**Status: PASS ✅**
- File: `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java`
- Line 260: `.category(request.getCategory() == null ? null : request.getCategory().toUpperCase().replace(" ", "_"))`
- Evidence: `git diff HEAD` confirmed. Null-safe.

### Change 4: AlgorithmEditor.jsx — CATEGORY_REVERSE_MAP
**Status: PASS ✅**
- File: `frontend/src/pages/Contributor/AlgorithmEditor.jsx`
- Lines 23-25: `const CATEGORY_REVERSE_MAP = Object.fromEntries(CATEGORIES.map(c => [c.toUpperCase().replace(/ /g, '_'), c]));`
- Line 71: `category: CATEGORY_REVERSE_MAP[a.category] || a.category || CATEGORIES[0]`
- Evidence: `git diff HEAD` confirmed. Fallback chain: map → raw → default.

### Test file: AlgorithmControllerTest.java
**Status: PASS ✅**
- File: `src/test/java/com/graphapp/controller/AlgorithmControllerTest.java` (UNTRACKED — not committed to git)
- Line 73: `assertEquals("PATH_FINDING", item.get("category"), "category is normalized on read: 'Path Finding' -> 'PATH_FINDING'");`
- This is the ONLY assertion change (from "Path Finding" to "PATH_FINDING") — encodes the pre-fix behavior vs post-fix.
- Evidence: `git diff HEAD` on test file returned empty (untracked). Direct file read confirmed assertion at line 73.

---

## V2 `mvn test` — Backend Test Suite

**Status: PASS ✅**

```
BUILD SUCCESS
Total time: 12.181 s
Finished at: 2026-08-04T13:04:15+07:00
Tests run: 65, Failures: 0, Errors: 0, Skipped: 0
```

Test breakdown:
| Test Class | Tests | Status |
|---|---|---|
| GraphappApplicationTests | 1 | ✅ |
| GraphColoringServiceImplTest | 7 | ✅ |
| LouvainCommunityServiceImplTest | 5 | ✅ |
| PageRankServiceTest | 3 | ✅ |
| TraversalServiceTest | 10 | ✅ |
| AlgorithmContributionServiceImplTest | 9 | ✅ |
| AlgorithmExecutionDispatcherTest | 3 | ✅ |
| CodeExecutionServiceTest | 8 | ✅ |
| ComparisonUtilsTest | 9 | ✅ |
| GraphGeneratorTest | 9 | ✅ |
| AlgorithmControllerTest | 1 | ✅ |
| **Total** | **65** | **ALL GREEN** |

Claim verified: 65 tests, 0 failures, 0 errors. ✅

---

## V3 Frontend Lint + Build

**Status: PASS ✅**

### Lint
```
$ npm run lint
> eslint . --ext .js,.jsx --report-unused-disable-directives --max-warnings 0
(exit 0)
```

### Build
```
$ npm run build
> vite build
✓ built in 5.09s
dist/index.html                    0.90 kB │ gzip:   0.43 kB
dist/assets/index-BgzCsAiy.css    43.77 kB │ gzip:   7.74 kB
dist/assets/index-5lKlxftV.js  1,329.09 kB │ gzip: 399.03 kB
```

Lint exit 0 with `--max-warnings 0` ✅. Build OK 5.09s ✅.

---

## V4 Live API QA

**Status: ⚠️ BLOCKED — MySQL unavailable**

### Attempted flow:
1. Backend was running on port 8080 (PID 18132) — confirmed via `netstat`
2. Killed backend to restart with latest code (the running instance had OLD code — confirmed by `CAT=Shortest Path` for contributed entry, not normalized)
3. MySQL is NOT running (no service, no Docker daemon, no standalone installation)
4. Backend cannot start without MySQL (application.properties: `spring.datasource.url=jdbc:mysql://localhost:3306/graph_db`)
5. Docker daemon is not available (`npipe:////./pipe/dockerDesktopLinuxEngine` — Docker Desktop not running)

### Evidence from the OLD backend (pre-restart, old code):
The available algorithms list showed:
```
ID= SLUG=dijkstra-shortest-path(python) NAME=Dijkstra Shortest Path(Python) CAT=Shortest Path SRC=CONTRIBUTED
```
This `CAT=Shortest Path` (NOT normalized) confirms the old code was running. The normalization fix (`SHORTEST_PATH`) would be active after restart with the new code.

### What would have been tested:
- **V4a:** CONTRIBUTOR execute → no 403 (SecurityConfig + @PreAuthorize changes)
- **V4b:** USER execute → works
- **V4c:** Category round-trip: submit "Shortest Path" → DB stores "SHORTEST_PATH" → API returns "SHORTEST_PATH"
- **V4d:** DB write-side proof via direct MySQL query

### Limitation:
Live API QA could not be completed. All other verifications (V1, V2, V3, V5, V6) are complete.

---

## V5 Edit-Form Category Mapping (CATEGORY_REVERSE_MAP)

**Status: PASS ✅ (static verification)**

Simulation via Node.js:
```
CATEGORY_REVERSE_MAP keys: 9
  SHORTEST_PATH => Shortest Path
  MINIMUM_SPANNING_TREE => Minimum Spanning Tree
  TRAVERSAL => Traversal
  CENTRALITY => Centrality
  CLIQUE => Clique
  GRAPH_COLORING => Graph Coloring
  COMMUNITY_DETECTION => Community Detection
  CLUSTERING => Clustering
  OTHER => Other
```

All 9 CATEGORIES entries map to valid options. ✅

Fallback chain: `CATEGORY_REVERSE_MAP[a.category] || a.category || CATEGORIES[0]`
- Known enum-style keys (e.g. "SHORTEST_PATH") → resolved to human-readable ✅
- Unknown keys (e.g. "WHATEVER_WEIRD") → fallback to raw value (not blank) ✅
- Null/undefined → CATEGORIES[0] = "Shortest Path" ✅

---

## V6 MST Risk Check

**Status: ⚠️ REAL FINDING**

### Data:
**CATEGORIES (AlgorithmEditor.jsx):**
```
'Shortest Path', 'Minimum Spanning Tree', 'Traversal', 'Centrality',
'Clique', 'Graph Coloring', 'Community Detection', 'Clustering', 'Other'
```

**BuiltinAlgorithmRegistry (in-memory, what the API serves for builtins):**
```
kruskal: category = "MST"
prim:    category = "MST"
```

**CATEGORY_REVERSE_MAP keys (computed from CATEGORIES):**
```
SHORTEST_PATH, MINIMUM_SPANNING_TREE, TRAVERSAL, CENTRALITY,
CLIQUE, GRAPH_COLORING, COMMUNITY_DETECTION, CLUSTERING, OTHER
```

### Mismatch:
`MST` (from BuiltinAlgorithmRegistry) is **NOT** in CATEGORY_REVERSE_MAP. The formula `c.toUpperCase().replace(/ /g, '_')` applied to "Minimum Spanning Tree" produces `MINIMUM_SPANNING_TREE`, not `MST`.

### Impact:
- The CATEGORY_REVERSE_MAP is only used in the AlgorithmEditor edit form (for contributed algorithms)
- Builtin algorithms are NOT editable via the form (they're in-memory, not DB-editable)
- However, if a contributed algorithm were to have category "MST" (via API submission), the edit form would display raw "MST" (not blank, but not the human-readable "Minimum Spanning Tree")
- **Severity: LOW** — unlikely in practice, but a design inconsistency between BuiltinAlgorithmRegistry ("MST") and DataSeeder/CATEGORIES ("Minimum Spanning Tree")

### Recommendation:
Either:
1. Change BuiltinAlgorithmRegistry to use "MINIMUM_SPANNING_TREE" for kruskal/prim, OR
2. Add an explicit `'MST': 'Minimum Spanning Tree'` entry to CATEGORY_REVERSE_MAP

---

## Cleanup

**Status: ✅**

- Backend process (PID 18132) was stopped during verification (attempted restart)
- No source or test files were modified
- No containers were started or stopped
- MySQL was already down before verification began

---

## Summary

| Check | Verdict | Evidence |
|---|---|---|
| V1 Static Review (4 changes) | **PASS** ✅ | git diff HEAD on all 4 files |
| V2 mvn test (65 tests) | **PASS** ✅ | BUILD SUCCESS, 65/0/0 |
| V3 npm lint + build | **PASS** ✅ | lint exit 0, build 5.09s |
| V4 Live API QA | **BLOCKED** ⚠️ | MySQL unavailable |
| V5 CATEGORY_REVERSE_MAP | **PASS** ✅ | 9/9 keys map correctly |
| V6 MST Risk Check | **REAL FINDING** ⚠️ | MST not in REVERSE_MAP |

**Final verdict: Code changes verified correct. Tests pass. Frontend builds clean. One design inconsistency found (MST category — LOW severity). Live API QA blocked by infrastructure (MySQL down).**

## LIVE QA EVIDENCE (orchestrator-run, 2026-08-04 14:49-14:54, backend 8081 = fresh jar with T1-T4+MST fix)

Environment recovered: Docker engine restarted (was down), MySQL container healthy, local backend on 8081 from `target/graph-algorithm-system-1.0.0.jar` (built 14:24 with all fixes). Leftover stale backend PID 21000 (from earlier aborted subagent) was occupying 8081 and answered with old code — killed, fresh jar bound. docker exec mysql needed long-form args (--host/--user/--password) due to PowerShell arg mangling.

| Item | Result | Evidence |
|------|--------|----------|
| F1 | PASS | `mvn test` 65 tests, 0 failures (run twice: verifier + MST-fix worker) |
| F2 | PASS | POST /api/contributor/algorithms category="Shortest Path" → DB `SELECT category` = SHORTEST_PATH (id=41) |
| F3 | PASS | GET /api/user/algorithms/available (USER token): 13/13 categories normalized — dijkstra/bellman-ford/a-star=SHORTEST_PATH, kruskal/prim=MINIMUM_SPANNING_TREE (MST fix live!), bfs/dfs=TRAVERSAL, pagerank=CENTRALITY, max-clique=CLIQUE, graph-coloring=GRAPH_COLORING, louvain=COMMUNITY_DETECTION, contributed rows (DB stores "Shortest Path") read back SHORTEST_PATH. Zero categories with space/lowercase. |
| F4 | PASS | POST /api/user/algorithms/execute as CONTRIBUTOR (role promoted via DB before login) → HTTP 200 (pre-fix this was 403) |
| F5 | PASS | POST /api/user/algorithms/execute as USER → HTTP 200 |
| F6 | PASS | node sim of CATEGORY_REVERSE_MAP: 9/9 keys round-trip true; M["SHORTEST_PATH"] === "Shortest Path" |

Notes:
- Builtin algorithms live in code registry (BuiltinAlgorithmRegistry) — DB has no BUILTIN rows because `app.seed-data.enabled=false`. /execute requires a DB row; inserted one dijkstra BUILTIN row (id=40) mirroring DataSeeder for the F4/F5 execution test. Category "Shortest Path" in that row is normalized on read by getAvailableAlgorithms → verified SHORTEST_PATH.
- Register/login/auth flow verified working (register 200, login 200, role promotion via SQL before login).
- Test users/graphs/submitted algorithms cleaned up from DB. QA backend processes terminated. Docker containers untouched.
- VERDICT: ALL F1-F6 PASS
