# Issues — fix-pagerank

## I1: GraphappApplicationTests.contextLoads fails without MySQL (pre-existing)
Baseline run 2026-08-02: `mvn test` → 44 tests, 43 pass, 1 error:
`com.graphapp.GraphappApplicationTests.contextLoads` — `Unable to open JDBC Connection for DDL execution [Communications link failure]`.
Cause: no reachable MySQL 8.0 (needs DB `graph_db`, user `graphuser`/`graphpass`). AGENTS.md documents this test requires a reachable DB. Environmental, NOT caused by plan changes, out of scope. Do not attempt to fix.
