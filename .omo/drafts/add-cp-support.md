# Draft: Add CP (Constraint Programming) Support

## Status: awaiting-approval
## Approach: Add CP category to existing contributed system + constraint graph generator
## Next: Wait for user okay → write plan → user runs $start-work

## Findings

### Existing Infrastructure (80% done)
1. **Contributed algorithm system** - `AlgorithmContributionService` handles submit/draft/approve/reject flow
2. **Sandbox execution** - `CodeExecutionService` + `SandboxExecutionEngine` runs Python/Java/C++ in Docker
3. **Algorithm categories** - `BuiltinAlgorithmRegistry` has: SHORTEST_PATH, TRAVERSAL, CENTRALITY, GRAPH_COLORING, CLIQUE, MINIMUM_SPANNING_TREE, COMMUNITY_DETECTION
4. **Graph generation** - `GraphGenerator` + `GraphService` create random/manual graphs
5. **Frontend contributor pages** - `AlgorithmList`, `AlgorithmEditor` for submitting algorithms

### What's Missing for CP
1. No `CONSTRAINT_PROGRAMMING` category in `BuiltinAlgorithmRegistry`
2. No constraint graph generator (graphs with variables, domains, constraints)
3. No CP algorithm templates for contributors
4. Frontend `AlgorithmLibrary.jsx` has hardcoded algorithm list (doesn't fetch from API)
5. No CP-specific visualization (variable nodes, constraint edges, domain display)

## Decisions

1. **Reuse contributed system** - CP algorithms are just contributed algorithms with category=CONSTRAINT_PROGRAMMING. No new execution path needed.
2. **Constraint graph = regular graph + metadata** - Vertices represent variables, edges represent constraints. Add `constraintData` JSON field to store domains/constraint types.
3. **No new dependencies** - CP solving happens in sandbox (user's Python code). No Choco/Java CP solver needed in backend.
4. **Minimal frontend changes** - Add CP category filter, update AlgorithmLibrary to fetch from API, add constraint graph visualization hints.

## Scope
- Backend: 3 files modified, 1 new file
- Frontend: 3 files modified
- Templates: 2 new Python CP examples
