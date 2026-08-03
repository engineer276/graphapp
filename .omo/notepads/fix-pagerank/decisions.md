# Decisions — fix-pagerank

## D1: Follow GraphColoring/Louvain package-private method pattern
`calculatePageRankOnGraph(Graph<String, DefaultEdge>, double, int)` returns `Map<String, Double>`, package-private, in `PageRankService`. `calculatePageRank(Long, Double, Integer)` delegates to it. Mirrors `colorGraph` / `detectCommunities`.

## D2: No Mockito needed
Plan says "JUnit 5 + Mockito" but the referenced test pattern (AlgorithmServiceImplTest) uses plain JUnit 5 with `new ServiceImpl(null, null)`. The new method takes a plain JGraphT graph — no mocking required. Simpler wins.

## D3: Triangle equality with FP delta
Symmetric graphs converge to equal scores but floating-point accumulation can leave ~1e-16 noise. Use `assertEquals(expected, actual, 1e-9)`.

## D4: Scope guards
NO changes to: controllers, AlgorithmExecutionDispatcher, JGraphTConverter, frontend, other algorithm services. Only `PageRankService.java` + new test file.

## D5: GraphappApplicationTests failure is environmental
Baseline `mvn test` fails ONLY on `contextLoads` (no MySQL). Not caused by this work. Gate: 43 unit tests + new PageRankServiceTest must pass; contextLoads failure must remain the ONLY failure (same reason).
