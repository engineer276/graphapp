
## 2026-08-04 12:27:48 Task: frontend-category-reverse-map
- File: frontend/src/pages/Contributor/AlgorithmEditor.jsx
- Added CATEGORY_REVERSE_MAP (Object.fromEntries over CATEGORIES) + load-site conversion: category: CATEGORY_REVERSE_MAP[a.category] || a.category || CATEGORIES[0]
- RED sim (pre-edit): DB 'SHORTEST_PATH' matched NO option -> blank/mismatch. GREEN sim: SHORTEST_PATH->'Shortest Path', GRAPH_COLORING->'Graph Coloring', COMMUNITY_DETECTION->'Community Detection', fallback WHATEVER_WEIRD->'WHATEVER_WEIRD'. 9/9 keys map to valid options.
- lint exit 0 (--max-warnings 0), build OK 5.90s.
- RISK: formula c.toUpperCase().replace(/ /g,'_') yields MINIMUM_SPANNING_TREE, NOT the 'MST' enum in the plan's backend list � 'MST' hits the || dbCategory fallback and displays raw 'MST' (not blank, but not pretty). If backend emits MST, add an explicit entry or normalize on backend side.
- No other page duplicates reverse-map logic (grep across frontend/src).

## 2026-08-04 12:28:00 Task: frontend-category-reverse-map
- File: frontend/src/pages/Contributor/AlgorithmEditor.jsx
- Added CATEGORY_REVERSE_MAP (Object.fromEntries over CATEGORIES) + load-site conversion: category: CATEGORY_REVERSE_MAP[a.category] || a.category || CATEGORIES[0]
- RED sim (pre-edit): DB 'SHORTEST_PATH' matched NO option -> blank/mismatch. GREEN sim: SHORTEST_PATH->'Shortest Path', GRAPH_COLORING->'Graph Coloring', COMMUNITY_DETECTION->'Community Detection', fallback WHATEVER_WEIRD->'WHATEVER_WEIRD'. 9/9 keys map to valid options.
- lint exit 0 (--max-warnings 0), build OK 5.90s.
- RISK: formula c.toUpperCase().replace(/ /g,'_') yields MINIMUM_SPANNING_TREE, NOT the 'MST' enum in the plan's backend list � 'MST' hits the || dbCategory fallback and displays raw 'MST' (not blank, but not pretty). If backend emits MST, add an explicit entry or normalize on backend side.
- No other page duplicates reverse-map logic (grep across frontend/src).
## [2026-08-04 12:29:49] Task: backend-category-and-403

- Implemented Option C (normalize on read+write) + Option A (specific security rule) per plan fix-category-sync-and-403.
- SecurityConfig.java: .requestMatchers("/api/user/algorithms/execute").hasAnyRole("USER", "CONTRIBUTOR") inserted at line 60, BEFORE broad /api/user/** rule (line 61). First-match-wins ordering confirmed via line numbers.
- AlgorithmController.java: method-level @PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR')") on executeAlgorithm (line 299) overrides class-level hasRole('USER') (line 27). Import was already present (line 19).
- Read normalization (line 227): String normalizedCategory = def.getCategory() == null ? "OTHER" : def.getCategory().toUpperCase().replace(" ", "_"); — null-safe, keeps null-category algorithms in list via 'OTHER' fallback (would NOT be dropped; unguarded toUpperCase would NPE and inner try-catch would skip the algorithm — regression avoided).
- AlgorithmContributionServiceImpl.toEntity() (line 260): .category(request.getCategory() == null ? null : request.getCategory().toUpperCase().replace(" ", "_")). NOTE: DTO AlgorithmSubmitRequest.category has NO @NotBlank/@NotNull → null guard required and added. update() (line 120) still writes raw category — read-side normalization covers it; plan scoped toEntity only.
- Conversion sims (node, exact expression): "Shortest Path"->SHORTEST_PATH, "Community Detection"->COMMUNITY_DETECTION, "SHORTEST_PATH"->SHORTEST_PATH (idempotent), "Graph Coloring"->GRAPH_COLORING, null->OTHER.
- Test suite: 65 tests green (BUILD SUCCESS). ONE existing assertion had to be updated (NOT a new test): AlgorithmControllerTest.brokenContributedAlgorithmDoesNotHideHealthyOnes line 73 asserted raw "Path Finding"; changed to "PATH_FINDING" because it encoded the pre-fix behavior. Test file was already untracked (pre-existing from earlier plan, never committed).
- Worktree pre-existing dirty state: inner try-catch + item.put("id") + catch-message changes in AlgorithmController were already uncommitted from previous session — NOT touched by this task (verified intact).
- Roles confirmed: Role enum = ADMIN, CONTRIBUTOR, USER.

## [2026-08-04 13:19:23] Task: verification

### Verification Results
- V1 Static Review: PASS — all 4 code changes verified via git diff HEAD
  - SecurityConfig.java: .hasAnyRole("USER","CONTRIBUTOR") before broad .hasRole("USER") ✅
  - AlgorithmController.java: @PreAuthorize on executeAlgorithm + read-side normalization ✅
  - AlgorithmContributionServiceImpl.java: toEntity() write-side normalization ✅
  - AlgorithmEditor.jsx: CATEGORY_REVERSE_MAP + form population fallback chain ✅
- V2 mvn test: PASS — 65 tests, 0 failures, 0 errors (BUILD SUCCESS)
- V3 npm lint + build: PASS — lint exit 0 (--max-warnings 0), build 5.09s
- V4 Live API QA: BLOCKED — MySQL not running (Docker daemon unavailable). Old backend had pre-fix code (CAT=Shortest Path not normalized). Cannot restart backend.
- V5 CATEGORY_REVERSE_MAP: PASS — 9/9 keys map to valid CATEGORIES options
- V6 MST Risk Check: REAL FINDING ⚠️
  - BuiltinAlgorithmRegistry uses "MST" for kruskal/prim
  - CATEGORY_REVERSE_MAP expects "MINIMUM_SPANNING_TREE" (from "Minimum Spanning Tree")
  - "MST" is NOT in CATEGORY_REVERSE_MAP
  - Impact: LOW (builtins not editable via form; only matters if contributed algo has category "MST")
  - Fix: either change registry to "MINIMUM_SPANNING_TREE" or add explicit 'MST'→'Minimum Spanning Tree' mapping

### Infrastructure Note
- Backend PID 18132 was running with OLD code (pre-fix). Killed during verification attempt to restart with new code.
- MySQL was not running. Docker Desktop not available. Backend cannot start without MySQL.
- No source/test files were modified during verification.

## 2026-08-04 � BuiltinAlgorithmRegistry MST fix
- Changed kruskal + prim categories from "MST" to "MINIMUM_SPANNING_TREE" in src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java (2 lines).
- Registry now conforms to backend normalization (toUpperCase().replace(" ", "_")); no other "MST" remains in src/ or frontend/src.
- .\mvnw.cmd test: BUILD SUCCESS � 65 tests, 0 failures/errors.

## [2026-08-04 14:55] Live QA completed — ALL PASS
- Leftover-process trap: aborted subagent sessions can leave backends running that answer on your QA port with stale code → always verify owning PID + command line before trusting HTTP results. PID 21000 (13:45, -cp target/classes, pre-MST-fix) caused phantom 403s on register/login.
- docker exec + PowerShell 5.1 mangles short mysql options (-h127.0.0.1 → host=127). Use long-form: --host= --user= --password= --batch --skip-column-names.
- PS 5.1: `2>$null` on native commands + $ErrorActionPreference="Stop" turns stderr warnings (mysql "insecure password") into terminating errors → use "Continue".
- Builtin algorithms are NOT in DB (app.seed-data.enabled=false) — registry code-only; /available merges registry + APPROVED contributed, normalizing on read (null → "OTHER"). /execute needs a real DB row (findById) → for QA, insert a BUILTIN row mirroring DataSeeder.
- SecurityConfig: /api/auth/** permitAll confirmed; execute rule sits before /api/user/** (correct order); class-level @PreAuthorize("hasRole('USER')") on AlgorithmController + method-level override on executeAlgorithm work as intended.
- Invoke-WebRequest returns 201 for graph generate (success) — don't treat != 200 as failure.
- Live QA evidence appended to .omo/start-work/verification-fix-category-sync-and-403/report.md; plan checkboxes T1-T4, F1-F6 all checked.
