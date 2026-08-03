---
slug: fix-louvain-community
status: awaiting-approval
intent: clear
review_required: false
pending-action: write .omo/plans/fix-louvain-community.md
approach: Add label remapping to detectCommunities() + fix tests
---

# Draft: fix-louvain-community

## Components (topology ledger)
| id | outcome | status | evidence path |
|----|---------|--------|---------------|
| C1 | detectCommunities() returns consecutive community IDs | active | src/main/java/com/graphapp/service/algorithm/LouvainCommunityServiceImpl.java:78-133 |
| C2 | Tests verify consecutive community IDs | active | src/test/java/com/graphapp/service/algorithm/AlgorithmServiceImplTest.java |

## Open assumptions (announced defaults)
| assumption | adopted default | rationale | reversible? |
|------------|-----------------|-----------|-------------|
| Community IDs should be consecutive (0, 1, 2, ...) | Yes | Frontend expects consecutive IDs for display | Yes |
| Existing tests need updating to verify consecutive IDs | Yes | Current tests only check equality, not consecutiveness | Yes |

## Findings (cited - path:lines)
1. **Non-contiguous community labels** — `detectCommunities()` (line 78-133) initializes each node with its own unique ID (0, 1, 2, 3...). When nodes merge, they adopt their neighbor's original ID, resulting in non-contiguous labels like {A: 0, B: 0, C: 5, D: 18}.
2. **No remapping step** — The algorithm returns raw labels without converting to consecutive integers. The `detect()` method (line 30-71) passes these raw labels to the frontend.
3. **Tests don't verify consecutiveness** — `separatesDisconnectedComponents()` only checks `communities.size() == 2`, not that IDs are {0, 1}. `cohesiveTriangleGroupsTogether()` only checks equality, not consecutiveness.

## Decisions (with rationale)
1. **Add remapping at end of detectCommunities()** — After the algorithm converges, collect all unique labels, sort them, and remap to consecutive integers (0, 1, 2, ...). This ensures the frontend displays correct community counts.
2. **Update tests to verify consecutiveness** — Add assertions that community IDs are consecutive integers starting from 0.

## Scope IN
- Add label remapping to `detectCommunities()` in LouvainCommunityServiceImpl
- Update existing tests to verify consecutive community IDs
- Add new test for non-contiguous label scenario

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
