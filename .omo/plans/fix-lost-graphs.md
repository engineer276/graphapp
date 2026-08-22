# fix-lost-graphs - Work Plan

## TL;DR (For humans)

**What you'll get:** Your saved graphs will reliably show up on the "My Graphs" page. When your login session expires, you'll be sent back to the login page instead of silently seeing "No graphs yet" with an unexplained error. Contributors and admins will also be able to view and manage their own graphs (they currently get blocked by the backend even though the frontend lets them navigate there).

**Why this approach:** There are two independent bugs. First, the backend returns a "403 Forbidden" (not "401 Unauthorized") when a login token expires, but the frontend only knows how to handle 401 — so it never sends you back to log in, and you're stuck looking at an empty page. Second, the frontend lets contributors visit "My Graphs", but the backend rejects them with 403 because it only allows the "USER" role. Fixing both the error code (403→401 for expired tokens) and the role check (allow contributors and admins) makes graphs reliably accessible.

**What it will NOT do:** It will not change how long your login lasts (still 24 hours), will not add auto-refresh of tokens, will not change which graphs belong to which user, will not alter the admin-only pages' security, and will not add a 403-logout handler (403 means "wrong role", not "expired" — logging out on 403 would destroy legitimate sessions).

**Effort:** Short
**Risk:** Low — the changes are small, surgical, and each has a focused test
**Decisions to sanity-check:** Contributors and admins are now allowed to create, view, and delete graphs (previously blocked by the backend even though the frontend let them navigate there).

Your next move: approve, then start work (e.g. `/start-work`). Full execution detail follows below.

---

> TL;DR (machine): Short effort, Low risk — fix 403→401 for expired JWTs via AuthenticationEntryPoint; widen graph endpoint role gate to USER+CONTRIBUTOR+ADMIN; add proactive JWT expiration check in authStore. No 403-logout handler (Metis C1: 403 ≠ expired).

## Scope

### Must have
- `SecurityConfig.java`: add `AuthenticationEntryPoint` (returns 401 JSON for unauthenticated) + `AccessDeniedHandler` (returns 403 JSON for insufficient role); add specific `/api/user/graphs/**` matcher with `hasAnyRole("USER","CONTRIBUTOR","ADMIN")` before the catch-all `/api/user/**` rule.
- `GraphController.java`: change `@PreAuthorize("hasRole('USER')")` → `@PreAuthorize("hasAnyRole('USER','CONTRIBUTOR','ADMIN')")`.
- `ExportController.java`: same `@PreAuthorize` change.
- `frontend/src/store/authStore.js`: on store initialization, decode JWT `exp` claim; if expired, call `logout()` (clears token + user + storage) so ProtectedRoute redirects to login.
- Backend integration test: expired/invalid JWT → 401 (not 403).
- Backend integration test: contributor role → can GET /api/user/graphs (200, not 403); admin role → 200; user role → 200 (no regression).
- Backend integration test: USER role hitting /api/admin/** → still 403 (no regression on admin gate).
- Frontend: `npm run lint` passes with zero warnings + manual browser verification (no unit test runner exists — only Playwright).

### Must NOT have (guardrails, anti-slop, scope boundaries)
- Do NOT change JWT expiration time (24h / 86400000ms stays as-is).
- Do NOT add refresh tokens, token rotation, or sliding sessions.
- Do NOT change graph user_id scoping logic in GraphService.
- Do NOT change assertOwner null-user-id behavior (GraphService.java:244-248).
- Do NOT change frontend role hierarchy or route guard roles in App.jsx.
- Do NOT add a 403 → logout handler in the frontend interceptor. 403 means "authenticated but wrong role" — logging out destroys legitimate sessions (e.g., a contributor hitting /api/user/upload-cv, or any user hitting an admin endpoint). The existing 401 handler is sufficient once the backend returns 401 for expired tokens. (Metis finding C1)
- Do NOT widen `/api/user/algorithms/**` — it already has `hasAnyRole("USER","CONTRIBUTOR")` in SecurityConfig.java:61. Note: AlgorithmController.java:28 has a class-level `@PreAuthorize("hasRole('USER')")` that partially conflicts with the URL-level widening, but fixing that is out of scope for this plan (it's a related latent bug, not the graphs bug).
- Do NOT touch `/api/admin/**` or `/api/contributor/**` endpoints.
- Do NOT change UploadController.java:18 (CV upload stays USER-only — only users request role upgrades).
- Do NOT add a frontend unit test framework (vitest/jest) — the project has no unit test runner; use lint + manual browser verification + Playwright if E2E is needed. (Metis finding C2)

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-after. Backend: JUnit 5 / Spring Boot Test (`@WebMvcTest` or `@SpringBootTest` with `MockMvc`). Frontend: `npm run lint` (zero warnings) + manual browser verification documented as evidence (no unit test runner available — Metis C2).
- Evidence: `.omo/evidence/fix-lost-graphs/task-<N>/` (test output logs, curl output, screenshots).

## Execution strategy

### Parallel execution waves

**Wave 1 (backend SecurityConfig — 1 todo):**
- Todo 1: ALL SecurityConfig changes (AuthenticationEntryPoint + AccessDeniedHandler + new graphs matcher) + test

**Wave 2 (controllers + frontend — 2 todos, parallel, both depend on Wave 1):**
- Todo 2: Widen @PreAuthorize on GraphController + ExportController + test (needs Todo 1's URL matcher for test to pass)
- Todo 3: JWT expiration check in authStore + lint + manual verification

**Wave 3 (end-to-end verification):**
- Final verification wave (F1-F4)

> **Why serialized Waves 1→2 instead of parallel:** Todo 1 and the original Todo 2 both edited `SecurityConfig.java`. Running them in parallel would cause a same-file merge conflict (Oracle review finding #1). Consolidating all SecurityConfig changes into Todo 1 eliminates the conflict; Todo 2 only touches controller files (different files, no conflict) but depends on Todo 1 because its test (contributor access) requires the URL matcher from Todo 1 to be in place.

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
|------|-----------|--------|---------------------|
| 1 | — | 2, 3 | — |
| 2 | 1 (needs URL matcher for test) | F1-F4 | 3 |
| 3 | 1 (needs 401 entry point for end-to-end verification) | F1-F4 | 2 |
| F1-F4 | 1,2,3 | — | each other |

## Todos
> Implementation + Test = ONE todo. Never separate.

- [x] 1. Add AuthenticationEntryPoint, AccessDeniedHandler, and graphs role matcher to SecurityConfig
  What to do: This todo makes ALL changes to `SecurityConfig.java` (no other todo touches this file — avoids same-file merge conflicts). Three additions:
  (a) Add a custom `AuthenticationEntryPoint` that returns HTTP 401 with JSON `{"status":401,"message":"Unauthorized","timestamp":<ms>}` for unauthenticated requests to secured endpoints. Currently absent → Spring's default `Http403ForbiddenEntryPoint` returns 403, which the frontend doesn't handle.
  (b) Add a custom `AccessDeniedHandler` that returns HTTP 403 with JSON `{"status":403,"message":"Forbidden","timestamp":<ms>}` for insufficient-role cases (improves current empty-body 403).
  (c) Add a NEW matcher line `.requestMatchers("/api/user/graphs/**").hasAnyRole("USER","CONTRIBUTOR","ADMIN")` BEFORE the existing `.requestMatchers("/api/user/**").hasRole("USER")` (line 63). Insert between line 62 (`/api/user/role-request`) and line 63 (`/api/user/**` catch-all). First-match-wins; specific must precede catch-all.
  Wire (a) and (b) into the `securityFilterChain` bean via `.exceptionHandling(eh -> eh.authenticationEntryPoint(...).accessDeniedHandler(...))`.
  Must NOT do: Do NOT change existing `requestMatchers` rules (only ADD the new graphs matcher). Do NOT change CSRF or session config. Do NOT modify JwtAuthenticationFilter. Do NOT change any controller files (that's Todo 2).
  Parallelization: Wave 1 | Blocked by: — | Blocks: 2, 3
  References (executor has NO interview context):
    - `src/main/java/com/graphapp/config/SecurityConfig.java:44-67` — the `securityFilterChain` bean to modify; add `.exceptionHandling(...)` and the new `.requestMatchers(...)` line.
    - `src/main/java/com/graphapp/config/SecurityConfig.java:49-64` — the `.authorizeHttpRequests(...)` chain; insert the new graphs matcher between line 62 and line 63.
    - `src/main/java/com/graphapp/config/SecurityConfig.java:30-31` — `@Value("${app.cors.allowed-origins}")` pattern; use the same `@Value("${app.jwt.secret}")` to inject the JWT signing key in tests.
    - `src/main/java/com/graphapp/controller/GraphController.java:85-93` — existing `ErrorResponse` record pattern to mirror for JSON error shape (the record is declared at line 97).
    - `src/main/java/com/graphapp/config/JwtAuthenticationFilter.java:40` — `if (jwtService.validateToken(token))` — expired tokens fail validation → no auth set → triggers the AuthenticationEntryPoint → now returns 401 instead of 403.
    - `src/main/java/com/graphapp/service/JwtService.java:26-28` — `getSigningKey()` decodes the Base64 secret via `Decoders.BASE64.decode(secret)` then `Keys.hmacShaKeyFor(...)`. Tests generating an expired token MUST use the same key derivation: inject `@Value("${app.jwt.secret}")`, decode with `Decoders.BASE64.decode(...)`, and create the key with `Keys.hmacShaKeyFor(...)`. Do NOT use a different key — the test would produce an invalid-signature token (rejected by `validateToken`), not an expired-but-valid token.
    - `src/main/java/com/graphapp/service/JwtService.java:31-41` — `generateToken(User)` shows the claim structure: `.subject(user.getEmail()).claim("userId", user.getId()).claim("role", user.getRole().name())`. The expired-token test should mirror this structure with `.expiration(new Date(System.currentTimeMillis() - 1000))` (past date).
    - `frontend/src/services/api.js:24` — frontend expects 401 to trigger logout; the entry point makes this work for expired tokens.
  Acceptance criteria (agent-executable):
    - `mvn test -Dtest=SecurityConfigTest` passes (new test class).
    - Test asserts: a GET to `/api/user/graphs` with no Authorization header returns HTTP 401 (not 403).
    - Test asserts: a GET to `/api/user/graphs` with an expired JWT returns HTTP 401 (not 403). The expired token MUST be generated using the same signing key as `JwtService` (inject `@Value("${app.jwt.secret}")`, decode with `Decoders.BASE64.decode(...)`, key with `Keys.hmacShaKeyFor(...)`), with `.expiration(new Date(System.currentTimeMillis() - 1000))` and a subject matching a seeded USER in the DB (see JwtAuthenticationFilter note below).
    - Test asserts: a GET to `/api/admin/dashboard` with a valid USER-role JWT returns HTTP 403 with JSON body containing `"status":403` (confirms AccessDeniedHandler works, and admin gate is unchanged).
    - **Critical test setup note:** `JwtAuthenticationFilter` (lines 42-48) loads the user from the **database** by JWT subject (email), NOT from JWT claims. It calls `userRepository.findByEmail(email)` and derives authorities from the DB entity via `JwtService.authoritiesFor(user)`. Therefore, every integration test that sends a JWT MUST also seed a matching `User` entity in the test DB (or mock `UserRepository`) with the correct role. A JWT with `role=USER` but no DB user → `findByEmail` returns empty → no auth set → 401, not the expected 200/403. Seed users for each role: `user@test.com` (Role.USER), `contributor@test.com` (Role.CONTRIBUTOR), `admin@test.com` (Role.ADMIN), each with a known BCrypt-hashed password.
  QA scenarios (name the exact tool + invocation):
    - Happy: `mvn test -Dtest=SecurityConfigTest#unauthenticatedRequestReturns401` — passes; Evidence: `.omo/evidence/fix-lost-graphs/task-1/test-401.log`
    - Happy: `mvn test -Dtest=SecurityConfigTest#expiredJwtReturns401` — passes; Evidence: `.omo/evidence/fix-lost-graphs/task-1/test-expired.log`
    - Failure: `mvn test -Dtest=SecurityConfigTest#insufficientRoleReturns403` — passes (confirms 403 still works for role mismatches, just not for unauthenticated); Evidence: `.omo/evidence/fix-lost-graphs/task-1/test-403.log`
  Commit: Y | fix(security): add AuthenticationEntryPoint, AccessDeniedHandler, and widen graphs role matcher

- [x] 2. Widen @PreAuthorize on GraphController and ExportController to include CONTRIBUTOR and ADMIN
  What to do: In `GraphController.java`, change class-level `@PreAuthorize("hasRole('USER')")` (line 20) → `@PreAuthorize("hasAnyRole('USER','CONTRIBUTOR','ADMIN')")`. In `ExportController.java`, same change (line 19). Both changes are required because Spring Security URL rules (from Todo 1's new matcher) and method-level `@PreAuthorize` are enforced **additively** — both must pass. Without the controller annotation change, contributors would pass the URL filter but get 403 from method security. Do NOT change `UploadController` (CV upload is role-upgrade-specific; keep USER-only — Metis M1).
  Must NOT do: Do NOT touch `SecurityConfig.java` (all SecurityConfig changes are in Todo 1 — avoids same-file merge conflict). Do NOT change `/api/user/**` catch-all rule. Do NOT change `/api/user/algorithms/**` (already correct at URL level; AlgorithmController class-level annotation is a known related issue, out of scope). Do NOT change `/api/admin/**` or `/api/contributor/**`. Do NOT touch UploadController.
  Parallelization: Wave 2 | Blocked by: 1 (needs the URL matcher from Todo 1 for the contributor-access test to pass — without the URL matcher, the catch-all `hasRole("USER")` blocks contributors at the filter level before the controller annotation even matters) | Blocks: F1-F4
  References (executor has NO interview context):
    - `src/main/java/com/graphapp/controller/GraphController.java:20` — `@PreAuthorize("hasRole('USER')")` to change.
    - `src/main/java/com/graphapp/controller/GraphController.java:18` — `@RequestMapping("/api/user/graphs")` confirms this controller is under the URL matcher from Todo 1.
    - `src/main/java/com/graphapp/controller/ExportController.java:19` — same `@PreAuthorize` to change.
    - `src/main/java/com/graphapp/controller/ExportController.java:17` — `@RequestMapping("/api/user/graphs")` confirms ExportController is also under the graphs URL matcher (export/import endpoints are at `/api/user/graphs/{id}/export/...` and `/api/user/graphs/import`).
    - `src/main/java/com/graphapp/controller/UploadController.java:18` — DO NOT CHANGE (CV upload stays USER-only).
    - `src/main/java/com/graphapp/service/GraphService.java:169-170` — `getAllGraphs` scopes by userId via `findByUserIdOrderByCreatedAtDesc`; widening role access does NOT change data scoping (contributors still only see their own graphs).
    - `src/main/java/com/graphapp/service/GraphService.java:244-248` — `assertOwner` checks `graph.getUserId() != null` before comparing; null-owned graphs accessible to anyone (unchanged — pre-existing, low severity, noted but not fixed).
    - `frontend/src/App.jsx:88` — frontend already allows `roles={['user','contributor']}` for `/user` routes.
    - `frontend/src/components/ProtectedRoute.jsx:6-10` — `ROLE_HIERARCHY` already grants contributor → user access.
  Acceptance criteria (agent-executable):
    - `mvn test -Dtest=GraphControllerRoleAccessTest` passes (new test class).
    - **Critical test setup note:** `JwtAuthenticationFilter` (lines 42-48) loads the user from the **database** by JWT subject (email), NOT from JWT claims. It calls `userRepository.findByEmail(email)` and derives authorities from the DB entity via `JwtService.authoritiesFor(user)`. Therefore, every test that sends a JWT MUST also seed a matching `User` entity in the test DB (or mock `UserRepository`) with the correct role. Seed users: `user@test.com` (Role.USER), `contributor@test.com` (Role.CONTRIBUTOR), `admin@test.com` (Role.ADMIN), each with a BCrypt-hashed password. The JWT for each test must have the matching email as its subject.
    - Test asserts: GET `/api/user/graphs` with a CONTRIBUTOR-role JWT (subject `contributor@test.com`, seeded CONTRIBUTOR user in DB) returns HTTP 200 with a JSON array (not 403).
    - Test asserts: GET `/api/user/graphs` with an ADMIN-role JWT (subject `admin@test.com`, seeded ADMIN user in DB) returns HTTP 200.
    - Test asserts: GET `/api/user/graphs` with a USER-role JWT (subject `user@test.com`, seeded USER user in DB) still returns HTTP 200 (no regression).
    - Test asserts: POST `/api/user/graphs/generate` with a CONTRIBUTOR-role JWT returns HTTP 201 (may need to mock GraphService or GraphRepository to avoid DB side effects; the test verifies authorization, not graph generation logic).
    - Test asserts: GET `/api/admin/dashboard` with a USER-role JWT still returns HTTP 403 (admin gate unchanged — regression guard).
  QA scenarios (name the exact tool + invocation):
    - Happy: `mvn test -Dtest=GraphControllerRoleAccessTest#contributorCanAccessGraphs` — passes; Evidence: `.omo/evidence/fix-lost-graphs/task-2/test-contributor.log`
    - Happy: `mvn test -Dtest=GraphControllerRoleAccessTest#adminCanAccessGraphs` — passes; Evidence: `.omo/evidence/fix-lost-graphs/task-2/test-admin.log`
    - Failure: `mvn test -Dtest=GraphControllerRoleAccessTest#userStillWorks` — passes (no regression); Evidence: `.omo/evidence/fix-lost-graphs/task-2/test-user.log`
  Commit: Y | fix(security): allow contributor and admin roles to access graph endpoints

- [x] 3. Add proactive JWT expiration check in authStore
  What to do: In `frontend/src/store/authStore.js`, modify the store initialization (line 62) so that after `loadToken()` returns a token, the code decodes the JWT `exp` claim using `jwtDecode` (already imported at line 2). The JWT `exp` claim is in **seconds** (UNIX timestamp) — compare `exp * 1000 < Date.now()`. If the token is expired, call the same storage-removal logic as `logout()` (remove `TOKEN_KEY` and `USER_KEY` from both localStorage and sessionStorage — see lines 98-101) and set `token: null` and `user: null` in the store. This prevents `ProtectedRoute` from ever letting an expired token through to a protected page (ProtectedRoute.jsx:17 redirects to `/login` when `token` is null). If the token is valid (not expired) or `jwtDecode` throws, keep the current behavior (set the token or null respectively). Wrap the decode in try/catch — a malformed token string should result in `token: null`, not a crash.
  Must NOT do: Do NOT change the `login` or `register` functions (fresh tokens are never expired). Do NOT change `persist` or `logout` functions. Do NOT add a token refresh mechanism. Do NOT add a timer/polling for mid-session expiration (check only on store init / page load — a token expiring while the tab is open will be caught on next API call via the 401 handler from Todo 1; this is an acceptable ceiling, document it with a `// ponytail: page-load check only; mid-session expiry caught by 401 interceptor` comment). Do NOT change `ProtectedRoute.jsx` (it already redirects when `token` is null). Do NOT add a frontend unit test framework.
  Parallelization: Wave 2 | Blocked by: 1 (needs 401 entry point from Todo 1 for end-to-end verification of mid-session expiry) | Blocks: F1-F4
  References (executor has NO interview context):
    - `frontend/src/store/authStore.js:2` — `import { jwtDecode } from 'jwt-decode'` (already imported, reuse it).
    - `frontend/src/store/authStore.js:5-6` — `TOKEN_KEY = 'graphgen_token'`, `USER_KEY = 'graphgen_user'` (used for storage removal).
    - `frontend/src/store/authStore.js:23-25` — `loadToken()` function; returns raw token string from localStorage/sessionStorage.
    - `frontend/src/store/authStore.js:27-34` — `loadUser()` function; returns parsed user object.
    - `frontend/src/store/authStore.js:61-63` — Zustand `create` call: `token: loadToken(), user: loadUser(), loading: false, error: null` — this is where the expiry check goes. Replace `token: loadToken()` with a function call that checks expiry.
    - `frontend/src/store/authStore.js:97-103` — `logout()` function showing the storage-removal pattern to inline (or extract a shared `clearStoredAuth()` helper if you prefer, but keep it in this file).
    - `frontend/src/store/authStore.js:47-59` — `userFromToken` function shows the pattern for `jwtDecode` + try/catch.
    - `frontend/src/components/ProtectedRoute.jsx:17` — `if (!token || !user)` — when token is null (expired), this redirects to `/login`. No change needed here.
  Acceptance criteria (agent-executable):
    - `npm run lint` passes with zero warnings (`--max-warnings 0`).
    - Manual browser verification (documented as evidence): (a) Store a manually-crafted expired JWT in localStorage (`localStorage.setItem('graphgen_token', '<expired-jwt>')`), navigate to `/user/graphs` — the app redirects to `/login` (not "Failed to fetch graphs"). (b) Store a valid JWT, navigate to `/user/graphs` — graphs load normally (no regression). (c) Store a malformed string (`localStorage.setItem('graphgen_token', 'not-a-jwt')`), navigate to any page — no crash, redirect to `/login`.
    - Evidence: screenshots + console output saved to `.omo/evidence/fix-lost-graphs/task-3/`.
  QA scenarios (name the exact tool + invocation):
    - Happy: `npm run lint` passes; then manual browser test (a) expired JWT → redirect to /login; Evidence: `.omo/evidence/fix-lost-graphs/task-3/lint.log`, `.omo/evidence/fix-lost-graphs/task-3/screenshot-expired.png`
    - Happy: manual browser test (b) valid JWT → graphs load; Evidence: `.omo/evidence/fix-lost-graphs/task-3/screenshot-valid.png`
    - Failure: manual browser test (c) malformed token → no crash, redirect to /login; Evidence: `.omo/evidence/fix-lost-graphs/task-3/screenshot-malformed.png`
  Commit: Y | fix(frontend): clear expired JWT on store init to prevent stale auth state

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit
- [x] F2. Code quality review
- [x] F3. Real manual QA
- [x] F4. Scope fidelity

## Commit strategy
- Todo 1 → `fix(security): add AuthenticationEntryPoint, AccessDeniedHandler, and widen graphs role matcher`
- Todo 2 → `fix(security): allow contributor and admin roles to access graph endpoints`
- Todo 3 → `fix(frontend): clear expired JWT on store init to prevent stale auth state`
- Each todo committed separately (atomic commits). No squash. Branch: `fix/lost-graphs-fetch-error`.

## Success criteria
1. A user with an expired JWT who navigates to `/user/graphs` is redirected to `/login` (not shown "Failed to fetch graphs").
2. A contributor role user can see their graphs on `/user/graphs` (HTTP 200, not 403).
3. An admin role user can see their graphs on `/user/graphs` (HTTP 200, not 403).
4. A regular USER role user sees no regression (graphs load as before).
5. A USER role user hitting `/api/admin/**` still gets 403 (admin gate unchanged).
6. All new backend tests pass: `mvn test -Dtest=SecurityConfigTest,GraphControllerRoleAccessTest`.
7. Frontend `npm run lint` passes with zero warnings; manual browser verification confirms expired-token redirect and valid-token no-regression.
8. The `assertOwner` data scoping is unchanged — contributors only see their own graphs, not other users' graphs.

## Known related issues (out of scope — documented for future work)
- `AlgorithmController.java:28` has class-level `@PreAuthorize("hasRole('USER')")` while `SecurityConfig.java:61` widens the URL to `hasAnyRole("USER","CONTRIBUTOR")`. Only some methods (lines 123, 343) have method-level overrides. Contributors hitting non-overridden algorithm endpoints get 403. Same class of bug as the graphs issue, but on algorithms — not fixed in this plan.
- `/api/user/request-upgrade` (under catch-all `SecurityConfig.java:63` `hasRole("USER")`) blocks contributors/admins. A contributor on the profile page (`App.jsx:42` allows contributor) would get 403 on this endpoint. Not fixed in this plan.
- `assertOwner` in `GraphService.java:244-248` allows any authenticated user to access graphs with `userId == null`. Pre-existing, low severity, widened slightly by this plan's role expansion. Not fixed in this plan.
- **DB role change while JWT is still valid (minor edge case — Oracle review finding #4):** `JwtAuthenticationFilter` (lines 42-48) loads the user's role from the **database** at request time, not from the JWT claims. If an admin demotes a USER→CONTRIBUTOR (or vice versa) in the DB while the user's JWT is still valid, the next request re-derives authorities from the new DB role. For the graphs endpoints this is *benign* (we now accept USER/CONTRIBUTOR/ADMIN). But if a role is revoked entirely (e.g., user deleted), `userRepository.findByEmail` returns empty → no auth set → the new AuthenticationEntryPoint returns **401** (not 403). The frontend `api.js:24` handler treats 401 as "session expired" → **logout + redirect to /login**. This is the correct outcome (a revoked user should be logged out), but it means a role *change* (not deletion) that drops the user below the threshold for some *other* endpoint (e.g., an admin demoted to USER loses `/api/admin/**` access) will surface as a 403 on that endpoint. Per the plan's guardrail (no 403→logout), the UI must NOT log out on that 403 — it should show an error toast via the store's catch block and keep the session. This plan does not add an explicit test for the role-revocation 401 path (it is covered implicitly by Todo 1's unauthenticated-401 test), and does not add special UI handling for mid-session role *reduction* beyond the existing 403-resilience guardrail. Documented here for completeness; not in scope.
