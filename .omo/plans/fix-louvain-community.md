# fix-louvain-community - Work Plan

## TL;DR (For humans)

**What you'll get:** Louvain Community Detection returns correct consecutive community IDs (0, 1, 2, 3) instead of non-contiguous raw labels (0, 5, 18).

**Why this approach:** Add label remapping at end of algorithm — collect unique labels, sort, remap to consecutive integers. Minimal change, follows existing pattern.

**What it will NOT do:** No changes to controller, dispatcher, frontend, or other algorithm services.

**Effort:** Short
**Risk:** Low — minimal code change, well-understood fix
**Decisions to sanity-check:** Remapping order (ascending by original label)

Your next move: Run `/start-work` to execute this plan.

---

> TL;DR (machine): Short effort, low risk. Add label remapping to Louvain detectCommunities() + fix tests.

## Scope
### Must have
- Add label remapping to `detectCommunities()` in LouvainCommunityServiceImpl
- Update existing tests to verify consecutive community IDs
- Add new test for non-contiguous label scenario

### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to controller endpoints
- No changes to AlgorithmExecutionDispatcher
- No changes to JGraphTConverter
- No changes to frontend
- No changes to other algorithm services

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-after + JUnit 5
- Evidence: .omo/evidence/ulw/<session>/<goalId>/a<attempt>/task-<N>-fix-louvain-community.<ext>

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

- [x] 1. Add label remapping to detectCommunities()
  What to do / Must NOT do: At end of `detectCommunities()` (after the while loop, before `return label`), add remapping logic: collect unique labels, sort them, create a mapping from old to new (0, 1, 2, ...), then remap all values in the label map. Do NOT change the algorithm logic, only add post-processing.
  Parallelization: Wave 1 | Blocked by: None | Blocks: 2
  References (executor has NO interview context - be exhaustive): src/main/java/com/graphapp/service/algorithm/LouvainCommunityServiceImpl.java:78-133 (detectCommunities method), src/test/java/com/graphapp/service/algorithm/AlgorithmServiceImplTest.java (existing tests)
  Acceptance criteria (agent-executed): `mvn test -Dtest=LouvainCommunityServiceImplTest` passes
  QA scenarios (name the exact tool + invocation): happy: run `mvn test -Dtest=LouvainCommunityServiceImplTest`, failure: run `mvn test` to verify no regressions
  Commit: Y | fix(algorithm): remap Louvain community labels to consecutive integers

- [x] 2. Update tests to verify consecutive community IDs
  What to do / Must NOT do: Update `separatesDisconnectedComponents()` to verify community IDs are {0, 1}. Update `cohesiveTriangleGroupsTogether()` to verify community IDs are {0, 1}. Add new test `nonContiguousLabelsAreRemapped()` that creates a graph where raw labels would be non-contiguous and verifies output is consecutive. Do NOT change test logic, only add/update assertions.
  Parallelization: Wave 2 | Blocked by: 1 | Blocks: F1-F4
  References (executor has NO interview context - be exhaustive): src/test/java/com/graphapp/service/algorithm/AlgorithmServiceImplTest.java (existing LouvainCommunityServiceImplTest class)
  Acceptance criteria (agent-executed): `mvn test -Dtest=LouvainCommunityServiceImplTest` passes with all tests green
  QA scenarios (name the exact tool + invocation): happy: run `mvn test -Dtest=LouvainCommunityServiceImplTest`, failure: run `mvn test` to verify no regressions
  Commit: Y | test(algorithm): verify Louvain consecutive community IDs

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit — verify all changes match scope IN, no scope OUT violations
- [x] F2. Code quality review — verify code follows existing patterns (Lombok, naming, imports)
- [x] F3. Real manual QA — run `mvn test` to verify all tests pass
- [x] F4. Scope fidelity — verify no controller, dispatcher, frontend, or other service changes

## Commit strategy
1. fix(algorithm): remap Louvain community labels to consecutive integers
2. test(algorithm): verify Louvain consecutive community IDs

## Success criteria
- `mvn test -Dtest=LouvainCommunityServiceImplTest` passes
- `mvn test` passes (no regressions)
- Community IDs are consecutive integers (0, 1, 2, ...)
- Frontend displays correct community count
