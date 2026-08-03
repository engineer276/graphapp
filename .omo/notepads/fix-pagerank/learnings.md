# Learnings — fix-pagerank

## Project conventions (from AGENTS.md + code inspection)
- Backend: Spring Boot 3.2 / Java 17 / Maven at repo root. Use `.\mvnw.cmd` on Windows (no system mvn needed).
- Lombok in use (`@Service @RequiredArgsConstructor @Slf4j` on services). Never hand-write getters/setters.
- Java package root `com.graphapp`; algorithm services under `service/algorithm/`.
- `PageRankService` is a DIRECT class (no interface) — unlike GraphColoring/Louvain which have interfaces.
- JGraphT is used for graph algorithms; `util/JGraphTConverter.toSimpleGraph(Graph)` bridges domain model → JGraphT.
- Existing test pattern (AlgorithmServiceImplTest.java): instantiate service with `new XServiceImpl(null, null)` and call the package-private graph method directly. JUnit 5, no Mockito in that file.
- GraphColoringServiceImpl.java:67 `colorGraph(Graph<String,DefaultEdge>)` and LouvainCommunityServiceImpl.java:67 `detectCommunities(...)` are the package-private testable-method pattern to follow.

## PageRank specifics
- `org.jgrapht.alg.scoring.PageRank` constructor: `new PageRank<>(graph, dampingFactor, maxIterations)`.
- JGraphT treats undirected edges as bidirectional for PageRank (incoming/outgoing = all incident edges), so `DefaultUndirectedGraph` works in tests.
- Chain A-B-C: B scores highest. Star center→leaves: center highest. Symmetric triangle: all scores equal (use small delta for FP safety).

## Commands
- Single test: `.\mvnw.cmd test -Dtest=PageRankServiceTest`
- Full: `.\mvnw.cmd test`
- Baseline (2026-08-02): 43/44 unit tests pass; ONLY `GraphappApplicationTests.contextLoads` fails due to no reachable MySQL (environmental, pre-existing, out of scope).

## Todo 1 done (2026-08-02)
- Added package-private calculatePageRankOnGraph(Graph<String,DefaultEdge>, double, int) returning Map<String,Double>; calculatePageRank(Long,Double,Integer) now delegates to it (defaults 0.85/100 still resolved in the public method, timing wraps the call).
- Import change: added org.jgrapht.Graph, removed com.graphapp.model.Graph import and qualified domain usages (com.graphapp.model.Graph graph = ..., getGraph return type) to avoid the name clash � exact GraphColoringServiceImpl pattern.
- mvnw test after change: 44 tests, 43 pass, ONLY GraphappApplicationTests.contextLoads error (MySQL link failure) � matches baseline. Public API untouched.

## Todo 2 done (2026-08-02)
- Added PageRankServiceTest.java (package com.graphapp.service.algorithm): plain JUnit 5, no Mockito/Spring. Instantiates 
ew PageRankService(null, null) and calls package-private calculatePageRankOnGraph(g, 0.85, 100) directly - mirrors GraphColoring/Louvain test pattern.
- 3 tests: chainGraphMiddleVertexRanksHighest (A-B-C -> B > A and B > C), starGraphCenterRanksHighest (center + 4 leaves -> center > each leaf), triangleGraphScoresAreEqual (A-B-C all connected -> pairwise equal within 1e-9 delta).
- Single run: .\mvnw.cmd test -Dtest=PageRankServiceTest -> 3/3 green. Full .\mvnw.cmd test: 47 tests, 46 pass, ONLY GraphappApplicationTests.contextLoads errors (MySQL link failure) - matches baseline + 3 new tests.

## [2026-08-02] Final Verification Wave results
- F1 Plan compliance audit: APPROVE (oracle, ses_03d6481e8ffe7NqLZLZ6YQzClw)
- F2 Code quality: APPROVE (orchestrator review - no new TODO/FIXME, Lombok/naming/imports clean; java-reviewer subagent aborted twice, gate executed directly)
- F3 Real manual QA: APPROVE (orchestrator ran mvn test: 47 tests, 46 pass, only pre-existing contextLoads DB failure)
- F4 Scope fidelity: APPROVE (orchestrator git diff 3ea0fd8..HEAD = exactly 2 files; forbidden areas empty; code-reviewer subagent aborted twice, gate executed directly)
- Commits: 99ef3ec feat(algorithm): add testable PageRank method | e0fbb15 test(algorithm): add PageRankServiceTest
