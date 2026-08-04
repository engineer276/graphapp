# F4 — Scope Fidelity Audit: category-unified-ui

**Date:** 2026-08-04
**Reviewer:** F4 (scope fidelity)
**Plan:** `.omo/plans/category-unified-ui.md`
**VERDICT: APPROVE**

## 1. Guardrail checks (per-plan "Must NOT" + task "Must NOT do")

| # | Check | Command | Result |
|---|-------|---------|--------|
| G1 | InputParameter model unchanged | `git diff -- src/main/java/com/graphapp/model/InputParameter.java` | PASS — empty diff |
| G2 | AlgorithmDefinition entity unchanged | `git diff --stat -- src/main/java/com/graphapp/model` | PASS — empty diff |
| G3 | DTOs unchanged | `git diff --stat -- src/main/java/com/graphapp/dto` | PASS — empty diff |
| G4 | Submit request unchanged | dto dir clean (G3), no diff in request classes | PASS |
| G5 | No DB migrations | `git diff --stat -- src/main/resources/db` | PASS — empty diff; no Flyway/Liquibase files added |
| G6 | No new npm dependencies | `git diff -- frontend/package.json` | PASS — empty diff |
| G7 | No custom React component type in inputParameters | Read `CategoryParameterUI.jsx` + `BuiltinAlgorithmRegistry.java` | PASS — registry uses only `vertex`/`number`; component switch handles exactly `vertex`/`number`/`select`/`text`/`boolean` |
| G8 | AlgorithmCategorySection.jsx untouched | `git diff -- frontend/src/components/RunAlgorithmPanel/AlgorithmCategorySection.jsx` | PASS — empty diff |
| G9 | Contributed submission flow untouched | `AlgorithmContributionServiceImpl.java` modified, but attributed to prior plans (ledger); no category-unified-ui task touches it | PASS |
| G10 | pom.xml unchanged | `git diff -- pom.xml` | PASS — empty diff |
| G11 | No temp/throwaway scripts left | Grep repo root + frontend/ for sim/test/tmp/bak/scratch | PASS — only `frontend/frontend.log`, which is **gitignored** (`git check-ignore` confirms); no stray scripts |

**11/11 PASS**

## 2. Changed-file classification

### Allowed — this plan
| File | Task | Notes |
|------|------|-------|
| `src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java` | 1 | Adds `List<InputParameter>` via a new `entry()` overload; existing 7-arg signature preserved (delegates with `List.of()`). Matches spec per-category exactly (SHORTEST_PATH=2 vertex, TRAVERSAL=1 vertex, CENTRALITY=2 number w/ defaults, GRAPH_COLORING=1 number m, MST/CLIQUE/COMMUNITY_DETECTION=empty). |
| `src/test/java/com/graphapp/service/BuiltinAlgorithmRegistryTest.java` | 1 | New file. Asserts per-builtin param lists. |
| `src/main/java/com/graphapp/controller/AlgorithmController.java` | 2 | inputParameters line present for contributed: `item.put("inputParameters", def.getInputParameters() != null ? def.getInputParameters() : List.of())`. Builtins carry `inputParameters` from the registry map (task 1) and pass through untouched. The file's other hunks (`id` field, per-algorithm try/catch, `@GetMapping("/available")` restore, `@PreAuthorize` on execute, `normalizedCategory`) are attributed to **prior plans** via `.omo/start-work/ledger.jsonl` + `.omo/plans/fix-category-sync-and-403.md`. |
| `src/test/java/com/graphapp/controller/AlgorithmControllerTest.java` | 2 | 3 new tests (lines 84/117/139: contributed w/ params, null → empty list, builtin passthrough). Older test at line 44 is pre-existing from prior plan. File lives in untracked dir created by a prior plan. |
| `frontend/src/components/RunAlgorithmPanel/CategoryParameterUI.jsx` | 3 | New file. Purely presentational, 5 types, reuses `input-field` class, no new CSS. |
| `frontend/src/components/AlgorithmPanel.jsx` | 4 | Imports CategoryParameterUI; replaces 3 useState with `paramValues`; hardcoded pagerank/graph-coloring/source/target/mColors blocks removed; `handleRun` builds params dynamically (vertex→sourceVertex/targetVertex, number→parameters, boolean gated on `val === true`); `runAlgorithm(currentAlgo, params)` object signature matches migrated graphStore. `MINIMUM_SPANNING_TREE` icon/label + `category || 'OTHER'` additions are additive (category-normalization fallout from prior plan). |

### Pre-existing — prior plans (out of scope, not flagged)
| File | Originating plan |
|------|------------------|
| `frontend/src/components/ResultsViewer.jsx` | prior (highlight-contributed-path) |
| `frontend/src/services/api.js` | prior (fix-contributed-algorithm-execution) |
| `frontend/src/store/graphStore.js` | prior (fix-contributed-algorithm-execution) |
| `src/main/java/com/graphapp/config/SecurityConfig.java` | prior (fix-category-sync-and-403) |
| `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java` | prior (fix-contributed-algorithm-execution / fix-category-sync-and-403) |
| `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java` | prior (fix-contributed-algorithm-execution) |
| `src/test/java/com/graphapp/service/AlgorithmContributionServiceImplTest.java` | prior |
| `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java` | prior |
| `frontend/src/pages/Contributor/AlgorithmEditor.jsx` | prior (fix-category-sync-and-403 — `CATEGORY_REVERSE_MAP`) |
| `AGENTS.md` | docs-only (2 lines: non-text-file handling guidance). Not code, not attributable to any category-unified-ui task. Noted, not a violation. |

### VIOLATIONS
**None.**

## 3. Scope-creep review
- `git status --porcelain` full scan done. No modified/added file outside the allowed-6 belongs to this plan.
- `.playwright-mcp/*.yml`, root `*.png` screenshots, `.serena/memories`, `.omo/**` are prior-plan artifacts/evidence — reported, not cleaned (per F4 mandate).
- `frontend/frontend.log` is gitignored (runtime log), not a leftover sim script.

## 4. Conclusion
All 11 guardrails PASS. The 4 tasks touched exactly the 6 allowed files (2 new, 4 modified). No custom component types, no schema/model/DTO changes, no migrations, no npm deps, no pom change, no submission-flow changes, no temp scripts. The only non-allowed modified files (AlgorithmEditor.jsx, AGENTS.md) and the extra AlgorithmController hunks are attributable to prior plans via the ledger and the fix-category-sync-and-403 plan doc.

**VERDICT: APPROVE**
