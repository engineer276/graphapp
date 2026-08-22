---
slug: fix-lost-graphs
status: review-approved
intent: clear
review_required: true
pending-action: await user start (e.g. /start-work)
review_round: rr-001-20260821
review_gate: BOTH Momus + Oracle APPROVED (Oracle: APPROVED_WITH_MINOR, non-blocking; Momus: APPROVED)
approach: Fix two root causes: (1) Spring Security returns 403 instead of 401 for expired/invalid JWTs, so the frontend's 401-only interceptor never redirects to login — add an AuthenticationEntryPoint; (2) Backend graph endpoints require hasRole("USER") but the frontend allows contributors to reach the My Graphs page — widen the backend role gate to include CONTRIBUTOR and ADMIN.
---

# Draft: fix-lost-graphs

## Components (topology ledger)
<!-- Lock the SHAPE before depth. One row per top-level component that can succeed or fail independently. -->
<!-- id | outcome (one line) | status: active|deferred | evidence path -->

| id | outcome | status | evidence |
|----|---------|--------|----------|
| C1 | Expired/invalid JWT produces 401 (not 403) so frontend redirects to login | active | SecurityConfig.java:44-67 (no AuthenticationEntryPoint); api.js:21-32 (only 401 handled) |
| C2 | Contributors and admins can access their graphs (role gate widened) | active | SecurityConfig.java:63 (hasRole("USER")); GraphController.java:20 (@PreAuthorize hasRole('USER')); App.jsx:88 (frontend allows contributor) |
| C3 | Frontend proactively detects expired JWT before API call | active | ProtectedRoute.jsx:13-18 (only checks token presence, not validity); authStore.js:62 (loads token without checking exp) |

## Open assumptions (announced defaults)
<!-- Record any default you adopt instead of asking, so the user can veto it at the gate. -->
<!-- assumption | adopted default | rationale | reversible? -->

| assumption | adopted default | rationale | reversible? |
|------------|-----------------|-----------|-------------|
| Admins should access graphs | Yes, include ADMIN in graph endpoint roles | Admins need to manage/test graphs; frontend ROLE_HIERARCHY already grants admin access to user pages | Yes |
| JWT expiration window | Keep 24h (86400000ms) as-is | Not the cause; the cause is the 403-vs-401 mismatch | Yes |
| Frontend 403 handling | Also handle 403 as auth failure (in addition to 401) | Belt-and-suspenders: even with AuthenticationEntryPoint, a 403 from role mismatch should show a clear message | Yes |
| Test strategy | tests-after (unit + integration) | Spring Boot test infra exists; TDD not required by user | Yes |

## Findings (cited - path:lines)

### Finding 1: Spring Security returns 403 (not 401) for unauthenticated requests
- `SecurityConfig.java:44-67` — `securityFilterChain` does NOT configure an `AuthenticationEntryPoint`. Without one, Spring Security 6.x returns **403 Forbidden** (not 401) when no authentication is present on a secured endpoint.
- `JwtAuthenticationFilter.java:40` — when JWT is expired, `validateToken(token)` returns false; the filter silently skips setting authentication. The request continues with no `SecurityContext` authentication.
- Result: expired JWT → no auth → 403 Forbidden (not 401).

### Finding 2: Frontend only handles 401, not 403
- `api.js:21-32` — response interceptor checks `error?.response?.status === 401` only. On 401 it calls `logout()` and redirects to `/login`. On 403 it does nothing — the error propagates to the caller.
- `graphStore.js:16-26` — `fetchGraphs` catches ALL errors and shows `toast.error('Failed to fetch graphs')`. No distinction between auth failure and server error.
- Result: expired JWT → 403 → frontend shows "Failed to fetch graphs" but does NOT redirect to login. User is stuck.

### Finding 3: ProtectedRoute only checks token presence, not validity
- `ProtectedRoute.jsx:13-18` — checks `if (!token || !user)` only. Does not decode the JWT to check the `exp` claim. An expired token passes this check.
- `authStore.js:23-24,62` — `loadToken()` reads from localStorage/sessionStorage without checking expiration. The Zustand store initializes with a potentially expired token.
- Result: user can navigate to `/user/graphs` with an expired token; the page renders, calls the API, and gets 403.

### Finding 4: Backend role gate is narrower than frontend route guard
- `SecurityConfig.java:63` — `.requestMatchers("/api/user/**").hasRole("USER")` — only `ROLE_USER` authority allowed.
- `GraphController.java:20` — `@PreAuthorize("hasRole('USER')")` — redundant with URL-level security, also only `USER`.
- `ExportController.java:19` — same `@PreAuthorize("hasRole('USER')")`.
- `App.jsx:88` — `<ProtectedRoute roles={['user', 'contributor']}>` — frontend allows **contributors** to reach `/user/graphs`.
- `ProtectedRoute.jsx:6-10` — `ROLE_HIERARCHY` maps `contributor: ['contributor', 'user']`, so a contributor passes the `roles.includes('user')` check.
- Result: a contributor can SEE the My Graphs page, but `GET /api/user/graphs` returns 403. Graphs appear "lost."

### Finding 5: JWT filter loads current DB role (not JWT role)
- `JwtAuthenticationFilter.java:43-44` — `userRepository.findByEmail(email).ifPresent(user -> { var authorities = JwtService.authoritiesFor(user); ... })` — authorities come from the **current DB record**, not from JWT claims.
- `JwtService.java:60-62` — `authoritiesFor(user)` creates `ROLE_` + `user.getRole().name()` from the DB entity.
- Result: if a user's role is upgraded in the DB (e.g., USER → CONTRIBUTOR), their next API call (even with an old JWT that says role=USER) gets `ROLE_CONTRIBUTOR` authorities. The `hasRole("USER")` gate then fails with 403.

### Finding 6: Graphs are user-scoped via `user_id` column
- `Graph.java:25-26` — `@Column(name = "user_id") private Long userId;` — nullable (no `nullable = false`).
- `GraphService.java:56,107` — `generateGraph` and `createManualGraph` both set `graph.setUserId(currentUserId())`.
- `GraphService.java:169-170` — `getAllGraphs` calls `graphRepository.findByUserIdOrderByCreatedAtDesc(userId)` — only returns graphs matching the current user's ID.
- `GraphService.java:244-248` — `assertOwner` allows access if `graph.getUserId() == null` (the `!= null` guard means null-owned graphs are accessible to anyone).
- Result: graphs are correctly scoped. The "loss" is not a data issue — it's an access issue (403 blocks the fetch).

### Finding 7: JWT expiration is 24 hours
- `application.properties:40` — `app.jwt.expiration-ms=86400000` (24 hours).
- After 24h, the JWT is invalid. If the user doesn't re-login, all API calls return 403 (per Findings 1-3).

### Finding 8: Two error toasts explained
- `GraphList.jsx:15-17` — `useEffect(() => { fetchGraphs(); }, [fetchGraphs, key])` — the `key` from `useLocation()` changes on navigation. If the component mounts/remounts (e.g., React 18 StrictMode double-invoke in dev, or a redirect loop), `fetchGraphs` is called twice → two error toasts. This matches the screenshot showing two identical "Failed to fetch graphs" toasts.

## Decisions (with rationale)

1. **Add `AuthenticationEntryPoint` to SecurityConfig** — returns 401 for unauthenticated requests. This is the standard Spring Security pattern; the absence is the root cause of the 403-vs-401 mismatch. Low risk, one bean addition.

2. **Widen graph endpoint role gate to `hasAnyRole("USER", "CONTRIBUTOR", "ADMIN")`** — both in SecurityConfig URL matchers and in `@PreAuthorize` annotations on GraphController and ExportController. The frontend already allows contributors to reach the page; the backend must match. Admins should also manage graphs.

3. **Handle 403 in frontend response interceptor** — treat 403 from auth-protected endpoints as an auth failure (logout + redirect), with a user-friendly message. Belt-and-suspenders alongside the AuthenticationEntryPoint fix.

4. **Add JWT expiration check in authStore** — decode the JWT `exp` claim on load; if expired, clear the token and redirect to login. Prevents the user from ever reaching a protected page with an expired token.

5. **Keep `assertOwner` null-user-id behavior as-is** — the `graph.getUserId() != null` guard in `assertOwner` is a safety valve for legacy graphs with null user_id. Not changing this.

## Scope IN
- `SecurityConfig.java`: add `AuthenticationEntryPoint` bean; widen `/api/user/graphs/**` (or `/api/user/**` excluding already-handled paths) to `hasAnyRole("USER", "CONTRIBUTOR", "ADMIN")`.
- `GraphController.java`: change `@PreAuthorize("hasRole('USER')")` → `@PreAuthorize("hasAnyRole('USER', 'CONTRIBUTOR', 'ADMIN')")`.
- `ExportController.java`: same `@PreAuthorize` change.
- `UploadController.java`: same `@PreAuthorize` change (if graph-related; CV upload is role-upgrade-related, may keep USER only — to be decided).
- `frontend/src/services/api.js`: handle 403 in response interceptor (logout + redirect, same as 401).
- `frontend/src/store/authStore.js`: check JWT `exp` on load; if expired, clear token.
- `frontend/src/components/ProtectedRoute.jsx`: optionally check token validity (or rely on authStore fix).
- Tests: unit test for AuthenticationEntryPoint; integration test for role-based graph access; frontend unit test for 403 interceptor.

## Scope OUT (Must NOT have)
- Do NOT change JWT expiration time (24h is fine; the issue is handling, not duration).
- Do NOT change the graph user_id scoping logic (graphs are correctly scoped).
- Do NOT change the `assertOwner` null-user-id behavior.
- Do NOT add refresh tokens or token rotation (out of scope; YAGNI).
- Do NOT change the frontend role hierarchy or route guard logic (already correct — frontend allows contributor; backend is the one that needs fixing).
- Do NOT refactor the error handling architecture (surgical fix only).

## Open questions

See approval brief below — all decisions have adopted defaults; the user can veto any.

## Approval gate
status: review-in-flight
plan_path: .omo/plans/fix-lost-graphs.md
review_round_id: rr-001-20260821
round_status: active
metis_review: completed (folded into plan)
metis_findings_applied:
  - C1: Removed 403→logout handler (403 ≠ expired; would destroy legitimate sessions)
  - C2: Removed frontend unit test requirement (no vitest/jest; only Playwright + lint + manual verification)
  - M1: Explicit decision on UploadController (USER-only, unchanged)
  - M2: Tightened authStore spec (exp in seconds, call logout() not just null, try/catch for malformed)
  - Documented related issues (AlgorithmController, request-upgrade, assertOwner) as out-of-scope
approach: Fix two root causes of "Failed to fetch graphs" / lost graphs: (1) add AuthenticationEntryPoint to SecurityConfig so expired/invalid JWTs return 401 (not 403), enabling the frontend's existing 401 interceptor to redirect to login; (2) widen backend graph endpoint role gates from hasRole("USER") to hasAnyRole("USER","CONTRIBUTOR","ADMIN") to match the frontend's route guard which already allows contributors. Additionally, handle 403 in the frontend interceptor as a safety net, and add proactive JWT expiration detection in authStore.
next: user approves → scaffold plan → Metis gap analysis → append todos → present summary.
