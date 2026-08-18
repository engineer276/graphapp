# role-upgrade-module-fixes - Work Plan

## TL;DR (For humans)

**What you'll get.** A complete role-upgrade module: admins can view a submitted CV inline and reject with a typed reason; users can see their own latest request status (pending/approved/rejected + note) and resubmit after rejection; approve/reject creates a notification; the frontend uses ONE unified layout where a Contributor sees both User and Contributor features (fixing the currently-broken role inheritance in `ProtectedRoute`). No endpoint renames — current `/api/user/upload-cv`, `/api/user/request-upgrade`, `/api/admin/role-requests/*` stay; only new GETs and a reject body are added.

**Why this approach.** The entity already has `reviewNote`/`reviewedAt` — the real gap is the service signature (`rejectRoleRequest(Long, Long)` takes no note) and missing GETs. Keeping endpoint names = zero frontend breakage on existing calls; the unified-layout fork (chosen by you) matches the PRD's "không tách route" intent and fixes the `ProtectedRoute` exact-role bug that currently blocks Contributors from `/user/*`. Resubmit-as-new-row preserves history and needs no PATCH endpoint. No polling — a human review resolves in hours/days.

**What it will NOT do.** No endpoint rename (F1 = keep). No PATCH/PUT on pending requests (F3 = lock + resubmit new row). No polling/SSE/websocket (F4). No approve-with-note (approve endpoint unchanged — `reviewedAt` already set). No new frontend unit-test framework (repo has none — `npm run lint` + manual QA). No DB migration file (`ddl-auto=update` adds the already-present columns automatically; columns already exist in the entity). No CV upload changes (UploadController stays). No `ContributorLayout` retained — it's deleted after routes migrate.

**Effort.** Backend: ~4 files edited (`UserServiceImpl`, `UserService`, `UserController`, `UserProfileController`, `SecurityConfig`) + 1 new test file. Frontend: ~8 files edited (`api.js`, `ChangeRolePage.jsx`, `RoleRequests.jsx`, `ProtectedRoute.jsx`, `UserLayout.jsx`, `App.jsx`, `authStore.js`, `Notifications.jsx`, `NotificationBell.jsx`, `ProfilePage.jsx`, `Header.jsx`, `AlgorithmList.jsx`, `AlgorithmEditor.jsx`) + 1 layout deleted (`ContributorLayout.jsx`). ~1-2 sessions.

**Risk.** MEDIUM. (1) `ProtectedRoute` change is cross-cutting — touches every guarded route; must verify admin still blocked from user-only pages and vice-versa. (2) CV serve reads from relative `uploads/cv` — path-traversal guard is security-critical. (3) `UserServiceImpl` has no existing tests — new test file establishes coverage on the exact methods being changed. (4) `SecurityConfig` matchers must be in correct order (specific before general) or CONTRIBUTOR/ADMIN access breaks. (5) Admin accessing `/user/algorithms` requires broadening `/api/contributor/**` to `hasAnyRole("CONTRIBUTOR","ADMIN")`.

**Decisions.** F1 keep names · F2 unified layout + hierarchical guards · F3 lock-pending + resubmit-new-row · F4 no polling · F5 notify on approve+reject · F6 tests-after (JUnit+Mockito service test + CV-serve controller test).

## Scope

### Scope IN
- **B1 serve CV:** `GET /api/admin/role-requests/{id}/cv` — read `<cvDir>/<cvFilePath>`, return `application/pdf` inline, 404 if file/request missing, 400 path-traversal.
- **B2 reject with note + notify:** extend `rejectRoleRequest` to accept `reviewNote`; set `reviewNote`+`reviewedBy`+`reviewedAt`; inject `NotificationService` into `UserServiceImpl`; `createNotification(ROLE_UPGRADE_REJECTED, ..., note)`. Also notify on approve (`ROLE_UPGRADE_APPROVED`).
- **B3 get my latest:** `GET /api/user/role-request` — current user's latest `RoleUpgradeRequestDTO` or 404; repo `findTopByUserIdOrderByCreatedAtDesc`. Requires `SecurityConfig` matcher for `/api/user/role-request` with `hasAnyRole("USER","CONTRIBUTOR")` (placed BEFORE the `/api/user/**` matcher). Requires `UserProfileController` to inject `UserService` (currently only injects `AuthService`, `RoleUpgradeRequestRepository`, `ActivityLogService`).
- **B4 naming:** F1 = keep. No rename. (Folded verification into F-frontend todo.)
- **B5 SecurityConfig for admin→contributor API:** broaden `.requestMatchers("/api/contributor/**")` from `hasRole("CONTRIBUTOR")` to `hasAnyRole("CONTRIBUTOR","ADMIN")` so admin can view the algorithm list (frontend nav shows algorithm items for admin per F2 decision).
- **F1 ChangeRolePage:** fetch mine on mount; render pending (disabled form + "under review") / approved (success) / rejected (reviewNote + Resubmit button → new request); no polling.
- **F2 admin RoleRequests:** CV viewer (auth blob fetch → objectURL → `<iframe>` inline); reject-with-note modal (textarea → `rejectRoleRequest(id, note)`); show username/`requestedRole`/`createdAt`.
- **F3 unified layout:** `ProtectedRoute` hierarchical (`admin`≥`contributor`≥`user`); extend `UserLayout` NAV with role-gated contributor items; migrate `/contributor/*` routes into `/user/*` tree with per-route guard `roles={['contributor','admin']}` on algorithm sub-routes; delete `ContributorLayout.jsx`. Rewrite all `/contributor/` **frontend route** strings (navigate/to/ROLE_REDIRECT) to `/user/` across 8 files (see todo 7 enumeration).

### Scope OUT (Must-NOT-Have)
- No endpoint rename. No PATCH/PUT on pending requests. No polling/SSE/WS. No approve-with-note. No new frontend test framework. No DB migration file. No CV upload changes. No `ContributorLayout` retention. No admin endpoint path changes. No change to `RoleUpgradeRequest` entity (already has the fields). No change to `RoleUpgradeRequestDTO` (already maps the fields). No algorithm-review flow changes. No backend enforcement of "one PENDING per user" — the frontend PENDING-lock (todo 5) is the sole guard; `getMyRoleRequest` returns the latest by `createdAt` regardless of status (accepted). No `RoleRejectionRequest` DTO (use `Map<String,String>` body — Ponytail). No rewrite of `contributionAPI` **API paths** in `api.js` (`/contributor/algorithms` stays — it's a backend API path, not a frontend route; backend `/api/contributor/**` is broadened to admin in B5).

## Verification strategy

**Backend (F6 = tests-after):**
- New `src/test/java/com/graphapp/service/UserServiceImplTest.java` — `@ExtendWith(MockitoExtension.class)`, mocks for `UserRepository`/`RoleUpgradeRequestRepository`/`ActivityLogService`/`NotificationService`. Tests: `approveRoleRequest_setsReviewedAtAndPromotesRole`; `rejectRoleRequest_setsReviewNoteAndReviewedAtAndStatus`; `rejectRoleRequest_sendsNotificationWithNote`; `approveRoleRequest_sendsNotification`; `listRoleRequests_returnsOnlyPending`. Pattern mirrors `AlgorithmContributionServiceImplTest`.
- CV-serve controller test — `@WebMvcTest(UserController.class)` or slice test: 200 `application/pdf` + `Content-Disposition: inline` on valid file; 404 on missing request; 404 on missing file; 400 on path-traversal `cvFilePath` (`..` / absolute). Use a temp dir for the cv-dir property.
- Run: `mvn test` (or `./mvnw test`). All green.

**Frontend:** `npm run lint` (ESLint `--max-warnings 0`) from `frontend/`. Then manual QA (see F3 final wave): ChangeRolePage pending/approved/rejected/resubmit; admin CV viewer opens; reject-with-note persists; contributor sees unified nav; user-only pages blocked from admin.

**Agent-executed QA per todo** — happy + failure paths, exact tool + invocation, evidence path. Zero human-intervention verification.

## Execution strategy

Two waves, strictly sequential (frontend depends on backend API):

**Wave 1 — Backend (todos 1-4):** service signature + notify, get-mine + SecurityConfig, serve-CV, broaden contributor API for admin. Each todo = impl + test in one. Run `mvn test` after todo 4.

**Wave 2 — Frontend (todos 5-8):** api.js wiring, ChangeRolePage status, admin page CV+note, unified layout. Run `npm run lint` after todo 8.

**Dependency:** todo 5 (api.js) blocks todos 6, 7, 8. After todo 5, todos 6, 7, 8 are mutually independent (can run in parallel). Within Wave 1, todos 1-4 are independent (todo 2 and 4 both touch SecurityConfig but different matchers — coordinate if parallel).

## Todos

### Wave 1 — Backend

- [x] 1. Extend reject to accept reviewNote + notify on approve/reject (UserServiceImpl + UserService + UserController)
  **References:**
  - `src/main/java/com/graphapp/service/UserService.java:26` — interface `rejectRoleRequest(Long requestId, Long adminId)` → change to `rejectRoleRequest(Long requestId, Long adminId, String reviewNote)`.
  - `src/main/java/com/graphapp/service/UserServiceImpl.java:33` — after `private final ActivityLogService activityLogService;` add `private final NotificationService notificationService;` (Lombok `@RequiredArgsConstructor` at line 28 handles injection).
  - `src/main/java/com/graphapp/service/UserServiceImpl.java:87-102` — `approveRoleRequest`: after `userRepository.save(user)` (line 98), add `notificationService.createNotification(request.getUserId(), "ROLE_UPGRADE_APPROVED", "Role upgrade approved", "Your request to become " + request.getRequestedRole().name() + " has been approved.", request.getId());`
  - `src/main/java/com/graphapp/service/UserServiceImpl.java:104-115` — `rejectRoleRequest`: change signature to `(Long requestId, Long adminId, String reviewNote)`; after `request.setReviewedBy(adminId)` add `request.setReviewNote(reviewNote);`; after save, add `notificationService.createNotification(request.getUserId(), "ROLE_UPGRADE_REJECTED", "Role upgrade rejected", "Your request to become " + request.getRequestedRole().name() + " was rejected." + (reviewNote != null && !reviewNote.isBlank() ? " Reason: " + reviewNote : ""), request.getId());`
  - `src/main/java/com/graphapp/controller/UserController.java:81-85` — `rejectRoleRequest`: change to accept `@RequestBody Map<String, String> body`; pass `body.get("reviewNote")` to service. **No new DTO (Ponytail — `Map<String,String>` suffices).** Approve endpoint unchanged.
  - `src/main/java/com/graphapp/service/NotificationService.java:12` — `createNotification(Long userId, String type, String title, String message, Long relatedId)` — exact signature to call.
  - Pattern reference: `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java:269-277` — how the algorithm-review flow calls `createNotification`.
  **Acceptance criteria:**
  - `UserService.rejectRoleRequest` signature is `(Long, Long, String)`.
  - `UserServiceImpl` field list includes `NotificationService notificationService` (Lombok-injected).
  - `rejectRoleRequest` sets `reviewNote`, `reviewedBy`, `reviewedAt`, `status=REJECTED`, and calls `createNotification` with type `ROLE_UPGRADE_REJECTED` and the note in the message.
  - `approveRoleRequest` calls `createNotification` with type `ROLE_UPGRADE_APPROVED` (behavior otherwise unchanged — still sets `reviewedAt`, promotes role).
  - `UserController.rejectRoleRequest` reads `reviewNote` from request body.
  - `mvn test -Dtest=UserServiceImplTest` passes (see test todo below — this todo includes the test).
  **QA happy:** Reject a pending request with note "CV lacks graph-algo experience" → DB row has `review_note`, `reviewed_at`, `status=REJECTED`; a Notification row exists for the user with type `ROLE_UPGRADE_REJECTED` and the note in `message`. Evidence: test `rejectRoleRequest_setsReviewNoteAndReviewedAtAndStatus` + `rejectRoleRequest_sendsNotificationWithNote` green; `verify(notificationService).createNotification(eq(userId), eq("ROLE_UPGRADE_REJECTED"), anyString(), contains("CV lacks graph-algo experience"), eq(requestId))`.
  **QA failure:** Reject with null/blank `reviewNote` → still sets status REJECTED + reviewedAt, notification message has no "Reason:" suffix, no NPE. Evidence: test `rejectRoleRequest_nullNoteStillSucceeds` green. Approve with missing user → `RuntimeException("User not found")` (unchanged). Evidence: existing path, test `approveRoleRequest_missingUserThrows`.
  **Commit:** `feat(role-upgrade): reject with reviewNote + notify on approve/reject`

- [x] 2. Add GET /api/user/role-request (current user's latest request) + SecurityConfig matcher + UserProfileController UserService injection
  **References:**
  - `src/main/java/com/graphapp/repository/RoleUpgradeRequestRepository.java:9` — add `Optional<RoleUpgradeRequest> findTopByUserIdOrderByCreatedAtDesc(Long userId);` (Spring Data JPA derived query; `Top1` also valid). Returns latest by `createdAt` regardless of status (accepted per Scope OUT — frontend PENDING-lock is the sole guard).
  - `src/main/java/com/graphapp/service/UserService.java:11` — add `RoleUpgradeRequestDTO getMyRoleRequest(Long userId);`.
  - `src/main/java/com/graphapp/service/UserServiceImpl.java` — add impl: `return roleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc(userId).map(this::toUpgradeDto).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No role request found for user: " + userId));` (`toUpgradeDto` stays private, called within impl). Import `org.springframework.web.server.ResponseStatusException` + `org.springframework.http.HttpStatus`.
  - `src/main/java/com/graphapp/controller/UserProfileController.java:26-28` — **add `private final UserService userService;`** to constructor (Lombok `@RequiredArgsConstructor` at line 22 handles injection). Currently injects only `AuthService`, `RoleUpgradeRequestRepository`, `ActivityLogService`.
  - `src/main/java/com/graphapp/controller/UserProfileController.java` — add `@GetMapping("/role-request")` method: resolve current user id via `authService.userIdFromEmail(SecurityContextHolder.getContext().getAuthentication().getName())`; call `userService.getMyRoleRequest(userId)`; return `ResponseEntity.ok(dto)`. The `ResponseStatusException(NOT_FOUND)` maps to 404 automatically.
  - `src/main/java/com/graphapp/config/SecurityConfig.java:61` — **CRITICAL**: add `.requestMatchers(HttpMethod.GET, "/api/user/role-request").hasAnyRole("USER", "CONTRIBUTOR")` **BEFORE** the existing `.requestMatchers("/api/user/**").hasRole("USER")` (matcher order matters — specific before general; without this, a CONTRIBUTOR JWT is blocked at the filter chain with 403 before reaching the controller). The controller `@PreAuthorize("hasRole('USER')")` at class level (line 23) must also be changed to `@PreAuthorize("hasAnyRole('USER','CONTRIBUTOR')")` OR the method annotated with `@PreAuthorize("hasAnyRole('USER','CONTRIBUTOR')")` (method-level overrides class-level).
  **Acceptance criteria:**
  - `RoleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc` exists.
  - `UserService.getMyRoleRequest(Long)` exists.
  - `UserServiceImpl.getMyRoleRequest` returns the latest DTO or throws `ResponseStatusException(NOT_FOUND)`.
  - `UserProfileController` injects `UserService`.
  - `SecurityConfig` has a matcher for `/api/user/role-request` with `hasAnyRole("USER","CONTRIBUTOR")` placed before `/api/user/**`.
  - `GET /api/user/role-request` with valid USER JWT returns 200 + DTO or 404.
  - `GET /api/user/role-request` with CONTRIBUTOR JWT returns 200 + DTO or 404 (not 403 — both SecurityConfig + controller allow it).
  **QA happy:** User with one PENDING request → 200, `status="PENDING"`, `reviewNote=null`. User with one REJECTED request → 200, `status="REJECTED"`, `reviewNote` populated. Contributor JWT → 200 or 404 (not 403). Evidence: `mvn test -Dtest=UserServiceImplTest#getMyRoleRequest_returnsLatest`.
  **QA failure:** User with no requests → 404. Two requests (older APPROVED, newer REJECTED) → returns the REJECTED one (latest by `createdAt`). Contributor with no requests → 404. Evidence: `getMyRoleRequest_returnsLatestWhenMultiple` + `getMyRoleRequest_404WhenNone`.
  **Commit:** `feat(role-upgrade): GET /api/user/role-request + SecurityConfig matcher for contributor`

- [x] 3. Add GET /api/admin/role-requests/{id}/cv (serve CV file inline)
  **References:**
  - `src/main/java/com/graphapp/controller/UserController.java:23` — class is `@PreAuthorize("hasRole('ADMIN')")`, base `/api/admin`. Add method `@GetMapping("/role-requests/{id}/cv")`.
  - `src/main/java/com/graphapp/controller/UploadController.java:24` — `@Value("${app.upload.cv-dir:uploads/cv}")` pattern; replicate the same `@Value` field in `UserController` (or inject a shared config — **recommended: duplicate the `@Value` field**; Ponytail: no new config class for one value).
  - `src/main/java/com/graphapp/model/RoleUpgradeRequest.java:35` — `cvFilePath` field (stores the UUID filename returned by UploadController).
  - Logic: load `RoleUpgradeRequest` by id (404 if missing); get `cvFilePath`; **path-traversal guard: reject if `cvFilePath` contains `/`, `\`, or `..`** (UploadController stores bare UUID+ext, so any path separator = attack); resolve `Paths.get(cvUploadDir).resolve(cvFilePath).normalize().toAbsolutePath()` and confirm it starts with `Paths.get(cvUploadDir).normalize().toAbsolutePath()` (belt-and-suspenders); if file missing → 404; return `ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cv.pdf\"").body(resource)`.
  - Use `org.springframework.core.io.UrlResource` or `FileSystemResource` for the body.
  **Acceptance criteria:**
  - `GET /api/admin/role-requests/{id}/cv` with valid id + existing file → 200, `Content-Type: application/pdf`, `Content-Disposition: inline`.
  - Missing request (bad id) → 404.
  - Existing request but file deleted from disk → 404.
  - `cvFilePath` containing `..` or `/` → 400 (path-traversal blocked).
  - Non-admin JWT → 403.
  **QA happy:** Upload a PDF via `/api/user/upload-cv` (filename = UUID.pdf), create a request with that `cvFilePath`, call `/api/admin/role-requests/{id}/cv` → 200, body is the PDF bytes, `Content-Type: application/pdf`. Evidence: controller test `serveCv_returnsPdfInline` green.
  **QA failure:** Request with `cvFilePath="../../etc/passwd"` → 400. Request id 999999 → 404. Request exists but `cvFilePath` points to deleted file → 404. Evidence: `serveCv_blocksPathTraversal` + `serveCv_404MissingRequest` + `serveCv_404MissingFile`.
  **Commit:** `feat(role-upgrade): GET /api/admin/role-requests/{id}/cv serves PDF inline`

- [x] 4. Broaden SecurityConfig `/api/contributor/**` to allow ADMIN (B5)
  **References:**
  - `src/main/java/com/graphapp/config/SecurityConfig.java:59` — change `.requestMatchers("/api/contributor/**").hasRole("CONTRIBUTOR")` to `.requestMatchers("/api/contributor/**").hasAnyRole("CONTRIBUTOR", "ADMIN")`. This allows an ADMIN JWT to call `contributionAPI` endpoints (`/api/contributor/algorithms`, etc.) which the frontend algorithm list/detail pages invoke when admin navigates to `/user/algorithms` (per F2 unified-layout decision, admin sees algorithm nav items).
  - No controller-level change needed — `ContributionController` (if it has `@PreAuthorize("hasRole('CONTRIBUTOR')")`) must also be broadened to `hasAnyRole("CONTRIBUTOR","ADMIN")`. **Verify by reading `ContributionController` class annotation; if present, change it.**
  **Acceptance criteria:**
  - `SecurityConfig` `/api/contributor/**` matcher uses `hasAnyRole("CONTRIBUTOR","ADMIN")`.
  - `ContributionController` class/method `@PreAuthorize` (if any) allows ADMIN.
  - An ADMIN JWT calling `GET /api/contributor/algorithms` returns 200 (not 403).
  **QA happy:** Admin JWT → `GET /api/contributor/algorithms` → 200 with list (or empty list if admin owns none). Evidence: controller test or manual curl with admin token.
  **QA failure:** USER JWT → `GET /api/contributor/algorithms` → 403 (unchanged — user still blocked). Evidence: manual curl with user token.
  **Commit:** `feat(role-upgrade): allow ADMIN to access /api/contributor/** endpoints`

### Wave 2 — Frontend

- [x] 5. Wire new backend endpoints in frontend/src/services/api.js
  **References:**
  - `frontend/src/services/api.js:65-74` — `userAPI` object: add `getRoleRequestCv: (id) => api.get(\`/admin/role-requests/${id}/cv\`, { responseType: 'blob' })`.
  - `frontend/src/services/api.js:71-73` — change `rejectRoleRequest: (id) => api.post(\`/admin/role-requests/${id}/reject\`)` → `rejectRoleRequest: (id, reviewNote) => api.post(\`/admin/role-requests/${id}/reject\`, { reviewNote })`.
  - `frontend/src/services/api.js:100-103` — `profileAPI`: add `getMyRoleRequest: () => api.get('/user/role-request')`.
  - `frontend/src/services/api.js:4` — `API_BASE_URL` already `/api` default; no change.
  **Acceptance criteria:**
  - `userAPI.getRoleRequestCv(id)` returns a Blob response.
  - `userAPI.rejectRoleRequest(id, reviewNote)` sends `{ reviewNote }` body.
  - `profileAPI.getMyRoleRequest()` calls `GET /user/role-request`.
  - `npm run lint` clean.
  **QA happy:** In browser devtools, calling `profileAPI.getMyRoleRequest()` hits `/api/user/role-request`; `userAPI.rejectRoleRequest(1, 'bad CV')` sends JSON body `{reviewNote: 'bad CV'}`. Evidence: devtools Network tab screenshot after manual QA in F3 wave.
  **QA failure:** Calling `getRoleRequestCv` with non-admin token → 403 handled by existing interceptor (not a new bug). Lint: `npm run lint` exits 0.
  **Commit:** `feat(role-upgrade-fe): wire getMyRoleRequest, getRoleRequestCv, reject-with-note`

- [x] 6. ChangeRolePage: status-aware + resubmit after rejection
  **References:**
  - `frontend/src/pages/ChangeRolePage.jsx:12-239` — current file: full upload+submit form, no status fetch, no resubmit.
  - `frontend/src/services/api.js:100-103` — `profileAPI.getMyRoleRequest` (added in todo 4).
  - `frontend/src/services/api.js:102` — `profileAPI.requestUpgrade` (existing, POST `/user/request-upgrade`).
  - `frontend/src/pages/ChangeRolePage.jsx:66` — `api.post('/user/upload-cv', formData, ...)` (keep; F1 = no rename).
  **Changes:**
  - On mount: `useEffect(() => { profileAPI.getMyRoleRequest().then(r => setMyRequest(r.data)).catch(() => setMyRequest(null)); }, [])`.
  - Render states:
    - `myRequest == null` (404, no prior request) → show form as today.
    - `myRequest.status === 'PENDING'` → disabled form (reason readonly, file input hidden), banner "Your request is under review since {createdAt}."
    - `myRequest.status === 'APPROVED'` → success screen (existing `submitted` branch, adapted): "You are now a Contributor." + link to `/user/algorithms` (the migrated route, see todo 8).
    - `myRequest.status === 'REJECTED'` → show `reviewNote` in a red box + "Resubmit" button that re-enables the form. On submit, create a **new** request (same flow: upload-cv → requestUpgrade). Do NOT update the old row.
  - Keep existing 5MB + PDF validation (`MAX_FILE_SIZE`, `validateFile`).
  - No polling (F4).
  - `user?.name` is **correct** — `frontend/src/store/authStore.js:53` maps JWT `displayName` claim → `name` on the user object (`name: claims.displayName ?? fallback?.name ?? claims.sub`). No change needed to the Name field; do NOT switch to `user.displayName` (that field does not exist on the authStore user object).
  **Acceptance criteria:**
  - User with no prior request → form renders, submit works, success state shows.
  - User with PENDING request → form disabled, banner with date.
  - User with REJECTED request → reviewNote shown, Resubmit enables form, new submit creates a new row (verify backend has 2 rows for the user after).
  - User with APPROVED request → success screen, link to `/user/algorithms`.
  - `npm run lint` clean.
  **QA happy:** Fresh user → submit → reload → PENDING banner. Admin rejects with note → reload → see note + Resubmit → submit new CV → reload → PENDING (new row). Evidence: manual QA recording + DB row count.
  **QA failure:** Upload a 6MB file → client validation rejects (existing). Upload a `.txt` → rejected (existing). Submit with empty reason → toast error (existing). GET `/user/role-request` 404 → form renders as "no prior request". Evidence: manual QA.
  **Commit:** `feat(role-upgrade-fe): ChangeRolePage status display + resubmit after reject`

- [x] 7. Admin RoleRequests: inline CV viewer + reject-with-note modal
  **References:**
  - `frontend/src/pages/Admin/RoleRequests.jsx:1-97` — current: table, approve/reject buttons, no CV viewer, reject sends no body, shows `User #{id}`.
  - `frontend/src/services/api.js:71-73` — `userAPI.rejectRoleRequest(id, note)` (updated in todo 4), `userAPI.getRoleRequestCv(id)` (added in todo 4).
  **Changes:**
  - Replace `User #{r.userId}` with `r.username` (already in DTO).
  - Add a "View CV" button per row → fetch `userAPI.getRoleRequestCv(r.id)` (blob) → `URL.createObjectURL(blob)` → open a modal/`<iframe>` with `src={objectUrl}` (inline PDF render). Revoke URL on close.
  - Reject button → open a modal with a `<textarea>` for `reviewNote` → confirm → `userAPI.rejectRoleRequest(r.id, note)` → reload list. Note is optional (backend accepts null/empty); allow empty submit. Modal must exist.
  - Approve button stays (no note).
  - Keep `toast` feedback.
  - Edge: blob fetch 403/404 → toast "CV unavailable".
  **Acceptance criteria:**
  - "View CV" opens a modal with the PDF rendered inline (not downloaded).
  - After reject, row disappears from the pending list (list filters `PENDING`).
  - `npm run lint` clean.
  **QA happy:** Click View CV → modal shows PDF. Reject with note "Needs more detail" → toast "Request rejected", reload, row gone. DB row has `review_note`. Evidence: manual QA + DB.
  **QA failure:** View CV when file deleted → toast "CV unavailable" (graceful). Reject with empty note → succeeds (backend allows). Evidence: manual QA.
  **Commit:** `feat(role-upgrade-fe): admin CV viewer + reject-with-note modal`

- [x] 8. Unified layout: hierarchical ProtectedRoute + extend UserLayout + migrate /contributor/* into /user/*
  **References:**
  - `frontend/src/components/ProtectedRoute.jsx:5-20` — current: `roles.includes(user.role)` exact. Change to hierarchical: define `ROLE_HIERARCHY = { admin: ['admin','contributor','user'], contributor: ['contributor','user'], user: ['user'] }`; check `ROLE_HIERARCHY[user.role].some(r => roles.includes(r))` — i.e., if the user's role-tier includes any of the allowed roles, grant access. (Admin accessing `roles={['user']}` page: admin's tier includes 'user' → allowed. User accessing `roles={['admin']}` page: user's tier is ['user'], doesn't include 'admin' → blocked.)
  - `frontend/src/pages/User/UserLayout.jsx:7-11` — `NAV` array: add contributor items conditionally. Change to a function `navFor(role)` returning the base user items + (if role==='contributor' or 'admin') the contributor items `{ to: '/user/algorithms', label: 'My Algorithms', icon: ListChecks }`, `{ to: '/user/algorithms/new', label: 'Submit Algorithm', icon: PlusCircle }`. Filter NAV by role in render.
  - `frontend/src/App.jsx:100-112` — delete `/contributor` route tree; move `AlgorithmList` + `AlgorithmEditor` under `/user/*`:
    - `<Route path="algorithms" element={<AlgorithmList />} />`
    - `<Route path="algorithms/new" element={<AlgorithmEditor />} />`
    - `<Route path="algorithms/:id/edit" element={<AlgorithmEditor />} />`
  - `frontend/src/App.jsx:18-20` — remove `ContributorLayout` import; keep `AlgorithmList`/`AlgorithmEditor` imports.
  - `frontend/src/pages/Contributor/ContributorLayout.jsx` — **delete file** (orphan after migration).
  - `frontend/src/pages/Contributor/AlgorithmList.jsx` + `AlgorithmEditor.jsx` — keep files (still used, just routed under `/user/*`). They stay in `pages/Contributor/` directory (organizational only).
  - `frontend/src/App.jsx:48-55` — `/user/change-role` guard is `roles={['user']}`; with hierarchy, admin IS admitted (admin tier includes 'user') — **accepted: admin viewing the upgrade form is harmless, admin won't submit**. Keep guard as-is.
  - `frontend/src/App.jsx:85-98` — `/user` route guard is `roles={['user']}`; change to `roles={['user','contributor']}` for explicitness (with hierarchy, `['user']` already admits contributor, but `['user','contributor']` is readable without knowing the hierarchy map).
  - **`frontend/src/App.jsx` — algorithm sub-routes MUST have their own per-route guard `roles={['contributor','admin']}`**, NOT just inherit the parent `/user` guard. With parent guard `['user','contributor']` + hierarchy, a plain USER is admitted to the `/user` layout and would reach `/user/algorithms` unless algorithm routes have their own guard. Add a nested guard group:
    ```jsx
    <Route element={<ProtectedRoute roles={['contributor','admin']}>}>
      <Route path="algorithms" element={<AlgorithmList />} />
      <Route path="algorithms/new" element={<AlgorithmEditor />} />
      <Route path="algorithms/:id/edit" element={<AlgorithmEditor />} />
    </Route>
    ```
    With hierarchy: user tier `['user'].some(r => ['contributor','admin'].includes(r))` → false → BLOCKED. Contributor tier `['contributor','user'].some(r => ['contributor','admin'].includes(r))` → true → ADMITTED. Admin → ADMITTED. ✓
  - Role badge colors (PRD mentions): UserLayout user menu shows `{user?.role}` in a generic pill (`bg-surface-container text-primary-700` at UserLayout.jsx:96-98). Update to role-specific: `user`→blue (`bg-blue-100 text-blue-700`), `contributor`→teal (`bg-teal-100 text-teal-700`), `admin`→purple (`bg-purple-100 text-purple-700`). Conditional classes on `user.role`. (PRD spec: xanh dương=User, tím=Admin, xanh ngọc=Contributor.)
  - **Rewrite all `/contributor/` FRONTEND ROUTE strings (NOT API paths) across these 8 files** (verified by grep):
    1. `frontend/src/pages/Contributor/AlgorithmList.jsx:55` — `navigate('/contributor/algorithms/new')` → `navigate('/user/algorithms/new')`
    2. `frontend/src/pages/Contributor/AlgorithmList.jsx:123` — `navigate(\`/contributor/algorithms/${a.id}/edit\`)` → `navigate(\`/user/algorithms/${a.id}/edit\`)`
    3. `frontend/src/pages/Contributor/AlgorithmEditor.jsx:164,179,262` — `navigate('/contributor/algorithms')` → `navigate('/user/algorithms')` (3 occurrences)
    4. `frontend/src/store/authStore.js:11` — `contributor: '/contributor/algorithms'` → `contributor: '/user/algorithms'` (ROLE_REDIRECT)
    5. `frontend/src/pages/Notifications.jsx:142` — `navigate(\`/contributor/algorithms/${notification.relatedId}/edit\`)` → `navigate(\`/user/algorithms/${notification.relatedId}/edit\`)`
    6. `frontend/src/components/NotificationBell.jsx:53` — `navigate(\`/contributor/algorithms/${notification.relatedId}/edit\`)` → `navigate(\`/user/algorithms/${notification.relatedId}/edit\`)`
    7. `frontend/src/pages/ProfilePage.jsx:170` — `navigate('/contributor/algorithms')` → `navigate('/user/algorithms')`
    8. `frontend/src/components/Header.jsx:21-22` — nav links `{ to: '/contributor/algorithms', ... }` → `{ to: '/user/algorithms', ... }`. **Verify if `Header.jsx` is used (may be orphaned by UserLayout/ContributorLayout)**; if used, rewrite `to` props; if orphaned, leave it (out of scope to delete unrelated dead code).
  - **DO NOT rewrite `frontend/src/services/api.js:82-88` `contributionAPI` paths** (`/contributor/algorithms` etc.) — these are **API paths** to backend `/api/contributor/**`, not frontend routes. Backend is broadened to admin in todo 4. Changing API paths without a backend route change would break the API calls (404).
  **Acceptance criteria:**
  - `ProtectedRoute` admits admin to `roles={['user']}` pages; blocks user from `roles={['admin']}` pages; admits contributor to `roles={['user']}` pages.
  - UserLayout renders contributor nav items only when `user.role === 'contributor' || 'admin'`.
  - `/contributor/*` URLs 404/redirect (routes removed); `/user/algorithms`, `/user/algorithms/new`, `/user/algorithms/:id/edit` work for contributors.
  - `ContributorLayout.jsx` file deleted.
  - No remaining `/contributor/` string references in `frontend/src` (except maybe comments).
  - Role badge colors match PRD.
  - `npm run lint` clean.
  **QA happy:** Login as contributor → land on `/user/graphs` (UserLayout) → nav shows "My Graphs", "Create New", "History", "My Algorithms", "Submit Algorithm" → click "My Algorithms" → AlgorithmList renders → role badge is teal. Login as user → nav has no algorithm items → badge blue. Login as admin → `/admin/*` works AND `/user/*` works (hierarchy) → badge purple.
  **QA failure:** User visiting `/user/algorithms` → BLOCKED (algorithm sub-routes have own guard `['contributor','admin']`; user tier `['user']` doesn't include either → redirect to `/`). Evidence: manual QA — user hits `/user/algorithms` → redirect. Admin visiting `/user/change-role` → ADMITTED via hierarchy (admin tier includes 'user') — **accepted: admin sees the upgrade form but won't submit; harmless**. Evidence: manual QA. Admin visiting `/user/algorithms` → ADMITTED (frontend) AND API call to `/api/contributor/algorithms` succeeds (todo 4 broadened SecurityConfig) — list renders (may be empty if admin owns no algorithms). Evidence: manual QA.
  **Commit:** `refactor(frontend): unified UserLayout + hierarchical role guards; migrate /contributor/* → /user/*`

## Final verification wave

- [x] F1. Plan compliance audit — every todo (1-8) implemented exactly as written; no extra files changed; Scope OUT items respected (no endpoint rename, no PATCH, no polling, no approve-with-note, no new test framework, no `contributionAPI` API path rewrite, no backend PENDING lock). Run `changed-files` + `git diff --stat` against the plan. Evidence: diff listing.
- [x] F2. Code quality review — `mvn test` green; `npm run lint` green; no new unrequested abstractions (no `RoleRejectionRequest` DTO — `Map<String,String>` body per Ponytail); `UserServiceImpl` constructor injection clean; CV serve path-traversal guard verified by test; `SecurityConfig` matcher order correct (specific before general). Evidence: `mvn test` + `npm run lint` output.
- [x] F3. Real manual QA — start stack (`docker compose up -d --build` + `docker compose --profile sandbox build` not needed for this feature); register a user; submit CV; login as admin; view CV inline; reject with note; login as user; see note; resubmit; admin approves; user becomes contributor; contributor sees unified nav with both user + algorithm items. Evidence: screen recording or step-by-step screenshots.
- [x] F4. Scope fidelity — no DB migration file added; `RoleUpgradeRequest` entity unchanged; `RoleUpgradeRequestDTO` unchanged; `UploadController` unchanged; `AlgorithmContributionServiceImpl` untouched; `ContributorLayout.jsx` deleted; no polling code in ChangeRolePage. Evidence: `git diff --stat` + grep for `setInterval` in ChangeRolePage.

## Commit strategy

One commit per todo (8 commits). Suggested messages:
1. `feat(role-upgrade): reject with reviewNote + notify on approve/reject`
2. `feat(role-upgrade): GET /api/user/role-request + SecurityConfig matcher for contributor`
3. `feat(role-upgrade): GET /api/admin/role-requests/{id}/cv serves PDF inline`
4. `feat(role-upgrade): allow ADMIN to access /api/contributor/** endpoints`
5. `feat(role-upgrade-fe): wire getMyRoleRequest, getRoleRequestCv, reject-with-note`
6. `feat(role-upgrade-fe): ChangeRolePage status display + resubmit after reject`
7. `feat(role-upgrade-fe): admin CV viewer + reject-with-note modal`
8. `refactor(frontend): unified UserLayout + hierarchical role guards; migrate /contributor/* → /user/*`

Final verification wave commits (if fixes needed): `fix(role-upgrade): <area> per F<N> verification`.

## Success criteria

- Admin can view a submitted CV inline in the browser (no download) and reject with a typed reason that persists to `review_note` and appears in the user's notification.
- User can see their latest request status (pending/approved/rejected + note) at `GET /api/user/role-request` and in ChangeRolePage; can resubmit after rejection (creates a new row).
- Approve/reject creates a `Notification` for the requesting user (types `ROLE_UPGRADE_APPROVED` / `ROLE_UPGRADE_REJECTED`).
- A Contributor sees ONE layout with both User features (graphs, history) and Contributor features (algorithms) in the nav; role badge is teal. A User sees only User features; badge blue. An Admin sees admin pages + can access user pages + can access contributor algorithm pages (SecurityConfig broadened); badge purple.
- `ProtectedRoute` is role-hierarchical: admin ≥ contributor ≥ user. Algorithm sub-routes have their own guard `['contributor','admin']` so plain users are blocked from `/user/algorithms`.
- `SecurityConfig` has a matcher for `/api/user/role-request` with `hasAnyRole("USER","CONTRIBUTOR")` placed before `/api/user/**`; `/api/contributor/**` broadened to `hasAnyRole("CONTRIBUTOR","ADMIN")`.
- `mvn test` green (including new `UserServiceImplTest` + CV-serve controller test). `npm run lint` green (`--max-warnings 0`).
- No endpoint renames; no DB migration file; `ContributorLayout.jsx` deleted; no polling; `contributionAPI` API paths in `api.js` unchanged; no backend PENDING lock (frontend-only guard).
