# fix-pagerank - Work Plan

## TL;DR (For humans)

**What you'll get:** A testable PageRank algorithm with unit tests verifying correctness on known graph structures.

**Why this approach:** Following the established pattern in GraphColoringServiceImpl/LouvainCommunityServiceImpl — expose a package-private method that takes a JGraphT graph directly, enabling testing without database dependency.

**What it will NOT do:** No changes to controller endpoints, dispatcher, frontend, or other algorithm services.

**Effort:** Short
**Risk:** Low - minimal code changes, well-established pattern
**Decisions to sanity-check:** The new method signature and test graph structures

Your next move: Run `/start-work` to execute this plan.

---

> TL;DR (machine): Short effort, low risk. Add testable PageRank method + unit test following existing GraphColoring/Louvain pattern.

## Scope
### Must have
- Add `calculatePageRankOnGraph(Graph<String, DefaultEdge>, double, int)` method to PageRankService
- Refactor `calculatePageRank(Long graphId, ...)` to use new method
- Add `PageRankServiceTest` with known graph structures
- Verify PageRank produces correct ranking (high-degree vertices score higher)

### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to controller endpoints
- No changes to AlgorithmExecutionDispatcher
- No changes to JGraphTConverter
- No changes to frontend
- No changes to other algorithm services

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-after + JUnit 5 + Mockito
- Evidence: .omo/evidence/ulw/<session>/<goalId>/a<attempt>/task-<N>-fix-pagerank.<ext>

## Execution strategy
### Parallel execution waves
> Target 5-8 todos per wave. Fewer than 3 (except the final) means you under-split.

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1 | None | 2 | None |
| 2 | 1 | F1-F4 | None |

## Todos
> Implementation + Test = ONE todo. Never separate.

- [x] 1. Add testable PageRank method to PageRankService
  What to do / Must NOT do: Add package-private `calculatePageRankOnGraph(Graph<String, DefaultEdge>, double, int)` method that returns `Map<String, Double>`. Refactor existing `calculatePageRank(Long graphId, ...)` to call this new method. Do NOT change method signatures, return types, or public API.
  Parallelization: Wave 1 | Blocked by: None | Blocks: 2
  References (executor has NO interview context - be exhaustive): src/main/java/com/graphapp/service/algorithm/PageRankService.java:27-94 (existing method), src/main/java/com/graphapp/service/algorithm/GraphColoringServiceImpl.java:67-87 (pattern to follow), src/main/java/com/graphapp/service/algorithm/LouvainCommunityServiceImpl.java:67-108 (pattern to follow)
  Acceptance criteria (agent-executed): New method exists, existing method calls it, all existing tests pass
  QA scenarios (name the exact tool + invocation): happy: run `mvn test -Dtest=PageRankServiceTest` (will fail until todo 2), failure: run `mvn test` to verify no regressions
  Commit: Y | feat(algorithm): add testable PageRank method

- [x] 2. Add PageRankServiceTest with known graph structures
  What to do / Must NOT do: Create `src/test/java/com/graphapp/service/algorithm/PageRankServiceTest.java` with tests for: simple chain (A→B→C), star graph (center→leaves), triangle (A↔B↔C). Verify PageRank scores are correct (high-degree vertices score higher). Do NOT mock JGraphT — test real algorithm behavior.
  Parallelization: Wave 2 | Blocked by: 1 | Blocks: F1-F4
  References (executor has NO interview context - be exhaustive): src/test/java/com/graphapp/service/algorithm/AlgorithmServiceImplTest.java (test pattern), src/main/java/com/graphapp/service/algorithm/PageRankService.java (new method to test)
  Acceptance criteria (agent-executed): `mvn test -Dtest=PageRankServiceTest` passes with all tests green
  QA scenarios (name the exact tool + invocation): happy: run `mvn test -Dtest=PageRankServiceTest`, failure: run `mvn test` to verify no regressions
  Commit: Y | test(algorithm): add PageRankServiceTest

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit — verify all changes match scope IN, no scope OUT violations
- [x] F2. Code quality review — verify code follows existing patterns (Lombok, naming, imports)
- [x] F3. Real manual QA — run `mvn test` to verify all tests pass
- [x] F4. Scope fidelity — verify no controller, dispatcher, frontend, or other service changes

## Commit strategy
1. feat(algorithm): add testable PageRank method
2. test(algorithm): add PageRankServiceTest

## Success criteria
- `mvn test -Dtest=PageRankServiceTest` passes
- `mvn test` passes (no regressions)
- PageRank produces correct ranking on known graph structures
- Code follows existing patterns (GraphColoring/Louvain)
