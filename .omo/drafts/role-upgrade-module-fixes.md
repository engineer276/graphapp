# Draft — role-upgrade-module-fixes

- **slug:** role-upgrade-module-fixes
- **intent:** clear
- **review_required:** false
- **classification:** Standard (backend ~5 files + frontend ~6 files; architecture-adjacent due to F3 layout merge)
- **status:** plan-written (Metis gap analysis complete; 4 BLOCKER + 7 GAP + 5 NIT folded into `.omo/plans/role-upgrade-module-fixes.md`; ADR-001 + glossary written)
- **date:** 2026-08-17
- **plan_path:** .omo/plans/role-upgrade-module-fixes.md
- **docs:** .omo/docs/adr-001-role-upgrade-api.md + .omo/docs/glossary.md
- **review_required:** false (CLEAR intent; user did not request high accuracy)

## Request
Fix the role-upgrade module end-to-end. Backend: (B1) serve-CV endpoint, (B2) reviewNote on reject, (B3) GET my-latest request, (B4) endpoint naming consistency. Frontend: (F1) status-aware ChangeRolePage + resubmit, (F2) admin page CV viewer + reject-with-note, (F3) unified Contributor/User layout. Direct code edits decided now; **plan only at this stage — no implementation.**

## Ground truth (verified against code — the supplied PRD was stale)
- `RoleUpgradeRequest` entity **already has** `reviewNote` + `reviewedAt` (model/RoleUpgradeRequest.java:37-38,46-47). DTO maps them (UserServiceImpl.toUpgradeDto:191,194).
- `UserService.rejectRoleRequest(Long, Long)` takes **no reviewNote** → reject never sets it (UserServiceImpl:105-115). `approveRoleRequest` already sets `reviewedAt` (line 92). **Real B2 gap = extend reject signature + populate.**
- Actual endpoints: `POST /api/user/upload-cv` (UploadController, `hasRole('USER')`, saves to `${app.upload.cv-dir:uploads/cv}`, returns `{filename}`), `POST /api/user/request-upgrade` (UserProfileController), `GET/POST /api/admin/role-requests[/{id}/approve|reject]` (UserController, `hasRole('ADMIN')`, reject has **no body**). **No serve-CV, no get-my-latest.**
- `UserServiceImpl` does **not** inject `NotificationService` → no notification on approve/reject (the algorithm-review flow in `AlgorithmContributionServiceImpl` does notify). Discovered inconsistency.
- Frontend is **partial, not empty**: `ChangeRolePage.jsx` (full upload+submit, 5MB+PDF validation, **no status display, no resubmit**), `RoleRequests.jsx` (admin table, **no PDF viewer, no reviewNote input, reject sends no body**, shows `User #{id}`), `api.js` wires `profileAPI.requestUpgrade` + `userAPI.listRoleRequests/approve/reject`.
- Frontend routing is **role-segregated** into 3 trees: `/user/*` (guard `['user']`), `/contributor/*` (guard `['contributor']`), `/admin/*`. `ProtectedRoute` (components/ProtectedRoute.jsx:14) = **exact role match** → a Contributor **cannot** access `/user/*` today. PRD claim "Contributor kế thừa toàn bộ quyền USER" is **false in the frontend**. PRD #5 (unified layout) is an architecture fork.
- CV dir default `uploads/cv` (relative). Multipart max 10MB backend / 5MB frontend-enforced.

## Components ledger
- **C1 backend-serve-cv** — `GET /api/admin/role-requests/{id}/cv`: read `<cvDir>/<cvFilePath>`, `Content-Type: application/pdf`, inline disposition, 404 if missing, path-traversal guard (bare filename only). Outcome: admin can view CV. (ev: UploadController.java, UserController.java)
- **C2 backend-reject-note** — extend reject to accept `reviewNote`; set `reviewNote`+`reviewedBy`+`reviewedAt`; (adopted default F5: also notify). Outcome: rejection reason persisted + user notified. (ev: UserServiceImpl.java:105, UserService.java:26)
- **C3 backend-get-mine** — new GET returns current user's latest `RoleUpgradeRequestDTO` or 404/empty; repo `findTopByUserIdOrderByCreatedAtDesc`. Outcome: user can see own status. (ev: UserProfileController.java, RoleUpgradeRequestRepository.java)
- **C4 backend-naming** — per Fork 1. (ev: UploadController, UserProfileController, UserController, ChangeRolePage.jsx:66, api.js:102)
- **C5 frontend-change-role** — status-aware ChangeRolePage (fetch mine, render pending/approved/rejected+note, resubmit after reject per Fork 3, no polling per Fork 4). (ev: ChangeRolePage.jsx)
- **C6 frontend-admin-role** — RoleRequests.jsx: CV viewer (blob+objectURL iframe, auth), reject-with-note modal, nicer user display. (ev: RoleRequests.jsx, api.js:73)
- **C7 frontend-unified-layout** — per Fork 2. (ev: App.jsx, UserLayout.jsx, ContributorLayout.jsx, ProtectedRoute.jsx)

## Adopted defaults (not questioned — recorded)
- Resubmit after rejection = **new request row** (not update existing). Matches existing create flow, preserves history, simplest.
- CV viewer = **blob fetch (JWT) → object URL → `<iframe>`/`<object>` inline embed**. Endpoint is auth-protected; raw URL in iframe can't send Authorization header.
- Path-traversal guard on serve: `cvFilePath` must be bare filename (UUID + ext); reject `..` and absolute paths.
- Approve endpoint **unchanged** (no reviewNote on approve; `reviewedAt` already set). PRD only asks note for reject.
- Admin endpoints stay at `/api/admin/role-requests` (already correct + frontend wired); only reject gains a body.

## Open forks (gate questions — await user)
- **F1** endpoint naming (owner; API surface; most blocking — frontend tasks depend on it).
- **F2** unified layout (owner; architecture; PRD explicitly asks for a proposal).
- **F3** pending-request behavior (owner; PRD asks).
- **F4** polling (owner; PRD asks).
- **F5** notifications on approve/reject (scope; user's PRD framing assumed they exist).
- **F6** test strategy (confirm; skill-mandated).

## Next workflow action
On user fork answers: write `.omo/plans/role-upgrade-module-fixes.md` (decision-complete, full template) + ADR-001 + glossary, run Metis gap analysis, then (review_required=false) offer the dual high-accuracy review. **No implementation; execution belongs to a separate worker session (e.g. /start-work).**
