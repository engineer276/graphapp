What this repo does: graphapp lets users create, import, edit and visualize graphs, run built-in algorithms, and contribute code for review and isolated execution. It has a Spring Boot API and a React frontend. This audit assumes several authenticated users share one deployment and submitted code is untrusted.

Audit date: 2026-12-16. Applied ponytail-audit plus the user's explicit request to clean confirmed issues. Used CodeGraph before reading application code and before changes. Existing skill-installation changes were preserved.

This is a focused audit of the highest-risk paths, not a claim that every file is safe. Eight confirmed findings follow; three were fixed. Findings left open are listed before resolved findings of the same severity.

## Must fix

1. **Algorithm requests can read another user's graph — OPEN.**
   - **What this is:** Graph CRUD checks the owner in `GraphService.assertOwner`, but algorithm services fetch entities directly. See [ShortestPathService](../../src/main/java/com/graphapp/service/algorithm/ShortestPathService.java#L469), [AlgorithmController](../../src/main/java/com/graphapp/controller/AlgorithmController.java#L49), and [AlgorithmExecutionDispatcher](../../src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java#L152).
   - **Problem:** User A can submit user B's graph ID to the shortest-path endpoint. The controller passes it through and the service loads it without an ownership check. The contributed-code route also serializes a graph loaded directly by ID.
   - **Fix:** Apply one ownership rule before every algorithm, comparison, clustering and compatibility read. Add cross-user API tests. Decide explicitly how ownerless legacy graphs should behave; currently CRUD permits them.
   - **If we skip it:** An authenticated user can learn private graph paths or other computed data. This needs a coordinated change across services, so it was left open under AGENTS.md's instruction to stop before broad changes.

2. **The direct execute endpoint bypasses contribution approval — OPEN.**
   - **What this is:** `AlgorithmExecutionDispatcher.execute` loads a definition by its ID. The comparison service separately filters for approved contributions. See [dispatcher](../../src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java#L73) and [comparison](../../src/main/java/com/graphapp/service/algorithm/comparison/AlgorithmComparisonService.java#L84).
   - **Problem:** A user can name a draft, pending or rejected contribution ID at `/api/user/algorithms/execute`. The dispatcher checks the source, but never approval status or the contributor's identity, before running its code.
   - **Fix:** Require APPROVED for public execution. Keep owner/admin test execution in its existing separate flow. Test each status and ensure denied requests never reach the sandbox.
   - **If we skip it:** The approval boundary and private-draft boundary are bypassed. The code still uses the Docker sandbox; this finding does not claim a host escape.

3. **Complete-graph generation can exceed the edge limit by orders of magnitude — OPEN.**
   - **What this is:** Request validation caps the requested edge count at 50,000, but COMPLETE generation ignores that count. See [request](../../src/main/java/com/graphapp/dto/GraphGenerationRequest.java#L25) and [generator](../../src/main/java/com/graphapp/util/GraphGenerator.java#L149).
   - **Problem:** A valid request with 10,000 vertices, one requested edge and COMPLETE mode attempts 49,995,000 edges. `addEdge` appends each object without checking the resulting size. Preview uses this same generator.
   - **Fix:** Check the model's projected edge count before allocating vertices or edges, and enforce the actual limit across generated, manual and imported graphs. Reject the request; do not silently return a partial complete graph.
   - **If we skip it:** One authenticated request can exhaust heap or stall the server; parallel users amplify the problem. The oversized case was established from the loop bounds, not executed against this machine.

4. **Sandbox output can block a program until timeout — OPEN.**
   - **What this is:** The engine waits for the process to exit before reading stdout and stderr. See [engine](../../src/main/java/com/graphapp/service/execution/SandboxExecutionEngine.java#L84).
   - **Problem:** A finite program that prints more than the OS pipe buffer can block while writing. The parent is waiting instead of draining the pipe, so the program is reported as timed out. Output collection also has no size bound.
   - **Fix:** Drain both streams while the process runs, cap retained output, and clean up the process/container on timeout or interruption. Test output larger than both pipe buffers and both streams at once.
   - **If we skip it:** Valid submissions fail and repeated noisy executions hold workers for the full timeout. No real Docker execution was available here, so this was verified by tracing the process/stream ordering rather than an end-to-end run.

5. **Suspended accounts retained access with existing JWTs — FIXED.**
   - **What this is:** The JWT filter loads the user for each valid token. See [filter](../../src/main/java/com/graphapp/config/JwtAuthenticationFilter.java#L42).
   - **Problem:** Login rejected inactive users, but token authentication did not check status. Suspending a logged-in user therefore left their token usable.
   - **Fix:** Authenticate only ACTIVE users and remove unused imports. Added a regression test covering ACTIVE, SUSPENDED and PENDING; the last two failed before the fix. Updated two existing test fixtures to describe active users explicitly.
   - **If we skip it:** Account suspension does not take effect until tokens expire. The new check addresses this for subsequent requests.

6. **Docker refused the sandbox's pre-created CID file — FIXED.**
   - **What this is:** The engine gives Docker a path for its container ID file, used when stopping timed-out runs. See [engine](../../src/main/java/com/graphapp/service/execution/SandboxExecutionEngine.java#L53).
   - **Problem:** `Files.createTempFile` left an existing file at the path. Docker's CID-file creation rejects an existing file, so normal execution could fail before submitted code ran.
   - **Fix:** Remove the reserved file before starting Docker, retaining the existing final cleanup. Added a mocked-process regression that refuses an existing CID path, simulates Docker writing it, and verifies removal after execution. It failed before the fix and passed after.
   - **If we skip it:** Both user execution and admin sandbox tests can fail even with images installed. Actual Docker image execution remains untested on this machine.

## Should fix

7. **Manual/imported graphs silently lose invalid edges — OPEN.**
   - **What this is:** Both manual creation and graph replacement look up edge endpoints by label. Imports call manual creation too. See [GraphService](../../src/main/java/com/graphapp/service/GraphService.java#L129) and [import](../../src/main/java/com/graphapp/service/ImportExportService.java#L81).
   - **Problem:** Given vertex A and edge A-to-B, the code cannot find B, skips that edge, saves the graph and reports success. In an update, old contents have already been cleared in memory before malformed replacement input is handled.
   - **Fix:** Validate the complete vertex/edge set before changing the entity; reject missing or duplicate labels and unknown endpoints. Reuse the same validation in create, update and import, with rollback/unchanged-data tests.
   - **If we skip it:** Saved data differs from what the user submitted without an error. Repeated endpoint scans also make large imports unnecessarily slow, but data integrity comes first.

8. **Protected auth helpers used the wrong request client and password field — FIXED.**
   - **What this is:** The frontend exposes `getMe` and `changePassword` helpers. See [authService](../../frontend/src/services/authService.js#L20).
   - **Problem:** They used bare Axios rather than the shared client that attaches the JWT. Password changes also sent `currentPassword`, while the backend reads `oldPassword`.
   - **Fix:** Reuse the existing authenticated API client for these two endpoints and send `oldPassword`. Updated the existing contract tests; both protected-helper tests failed before the fix and passed afterward. Public login/registration keep their existing transport.
   - **If we skip it:** Consumers of these helpers can receive authentication errors or send an unusable password-change body. Some pages may use other request paths; the audit does not claim every profile flow used these helpers.

## Validation and scope

- Backend: `./mvnw.cmd -q test` exited 0. 188 tests discovered: 186 passed, 2 skipped, zero failures/errors. The two real-Docker Python cases skip because the sandbox image/runtime is unavailable. Report log: `target/audit-maven-test.log`.
- Frontend: `npm test` passed all 20 tests in five files; `npm run lint` passed; `npm run build` passed. Vite reported a 1.52 MB main JavaScript chunk (about 431 KB gzip), which is a build warning, not a measured runtime regression.
- Verified changed application paths and related tests. No dependency or global configuration changes. No commit or deployment.
- Read: README overview; Maven/frontend dependency and build configuration; Docker Compose; security matching and JWT/login paths; graph CRUD; import/export; request DTOs; algorithm request dispatch and comparison; sandbox execution; frontend auth client/store; relevant existing tests.
- Not read in full: every algorithm implementation, admin/contributor workflows, every React page, all UI rendering/playback paths, all SQL/data seeding, and every test body. Tests running successfully do not establish that these areas were fully audited.
- Not run: live MySQL/production data, browser end-to-end flows, real Docker sandbox images, concurrent-load tests or dependency vulnerability scanning. No unused-code deletion was based solely on missing indexed references.

Verdict: Three confirmed defects fixed and checks pass, but address graph ownership, approval checks and graph-size enforcement before treating the shared deployment as safe. Five findings remain open; none of them is claimed fixed.
