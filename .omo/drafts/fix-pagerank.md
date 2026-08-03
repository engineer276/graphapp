---
slug: fix-pagerank
status: awaiting-approval
intent: clear
review_required: false
pending-action: write .omo/plans/fix-pagerank.md
approach: Add testable PageRank method + unit test following existing GraphColoring/Louvain pattern
---

# Draft: fix-pagerank

## Components (topology ledger)
| id | outcome | status | evidence path |
|----|---------|--------|---------------|
| C1 | PageRankService exposes testable `calculatePageRankOnGraph()` method | active | src/main/java/com/graphapp/service/algorithm/PageRankService.java |
| C2 | Unit test verifies PageRank correctness with known graph | active | src/test/java/com/graphapp/service/algorithm/PageRankServiceTest.java (new) |

## Open assumptions (announced defaults)
| assumption | adopted default | rationale | reversible? |
|------------|-----------------|-----------|-------------|
| JGraphT PageRank implementation is correct | Yes | Well-tested library, standard algorithm | Yes |
| Graph conversion via toSimpleGraph is correct | Yes | Used by other working algorithms | Yes |
| "Không hoạt động" means no test coverage, not wrong results | Yes | Code analysis shows correct logic, but no test to verify | Yes |

## Findings (cited - path:lines)
1. **No testable method in PageRankService** — `calculatePageRank(Long graphId, ...)` requires DB graph (line 27-94). Unlike GraphColoringServiceImpl.colorGraph() (line 67) and LouvainCommunityServiceImpl.detectCommunities() (line 67), there's no package-private method that takes a JGraphT graph directly.
2. **No dedicated PageRank test** — Only AlgorithmExecutionDispatcherTest.java mocks PageRankService (line 46). No test verifies algorithm correctness.
3. **Algorithm implementation is correct** — Uses JGraphT's `PageRank` class with proper damping factor (0.85) and iterations (100). The conversion via `toSimpleGraph()` creates correct directed/undirected graphs.
4. **Other algorithms follow testable pattern** — GraphColoringServiceImpl exposes `colorGraph(Graph)` and LouvainCommunityServiceImpl exposes `detectCommunities(Graph)` as package-private methods, enabling direct testing without DB.

## Decisions (with rationale)
1. **Add `calculatePageRankOnGraph(Graph<String, DefaultEdge>, double, int)` method** — Following the established pattern in GraphColoringServiceImpl/LouvainCommunityServiceImpl. Enables unit testing without DB dependency.
2. **Refactor `calculatePageRank(Long graphId, ...)` to use new method** — Maintains API compatibility while enabling testability.
3. **Add PageRankServiceTest** — Verify algorithm correctness with known graph structures (simple chain, star, triangle) and expected PageRank values.

## Scope IN
- Add testable `calculatePageRankOnGraph()` method to PageRankService
- Refactor existing `calculatePageRank()` to use new method
- Add PageRankServiceTest with known graph structures
- Verify PageRank produces correct ranking (high-degree vertices score higher)

## Scope OUT (Must NOT have)
- No changes to controller endpoints
- No changes to AlgorithmExecutionDispatcher
- No changes to JGraphTConverter
- No changes to frontend
- No changes to other algorithm services

## Open questions
None — exploration resolved all unknowns.

## Approval gate
status: awaiting-approval
