# ADR-001: Role-Upgrade API Surface and Frontend Role Hierarchy

**Date:** 2026-08-17
**Status:** Accepted (per user approval 2026-08-17)
**Relates to:** `.omo/plans/role-upgrade-module-fixes.md`

## Context

The role-upgrade module (User → Contributor promotion) has partial backend and partial frontend. A review identified five gaps; the supplied PRD was stale relative to the actual code in several places:

- The `RoleUpgradeRequest` entity **already** has `reviewNote` and `reviewedAt` columns — the real gap is the service signature `rejectRoleRequest(Long, Long)` which never receives a note.
- Endpoints already exist at `POST /api/user/upload-cv`, `POST /api/user/request-upgrade`, `GET/POST /api/admin/role-requests[/{id}/approve|reject]` — the PRD's proposed renames (`/api/user/role-request/...`) would break the existing frontend callers for no functional gain.
- The frontend is not empty: `ChangeRolePage.jsx` has a full upload+submit form; `RoleRequests.jsx` has an admin table; `api.js` wires the calls. Missing: status display, resubmit, CV viewer, reject-with-note.
- `ProtectedRoute` uses **exact role membership** (`roles.includes(user.role)`), so a Contributor cannot reach `/user/*` routes — the PRD's claim "Contributor kế thừa toàn bộ quyền USER" is **false in the frontend today**. The PRD asks for a unified layout, which requires fixing this guard.

## Decision

### 1. Endpoint naming: keep current, add GETs only (F1)

Do NOT rename `upload-cv` / `request-upgrade` / `role-requests`. Add:
- `GET /api/user/role-request` — current user's latest request (singular "request" because it returns one; admin plural stays).
- `GET /api/admin/role-requests/{id}/cv` — serve the CV PDF inline.

**Rationale:** Zero breakage on existing frontend calls. The slight naming mix (upload-cv / request-upgrade / role-request) is less costly than a rename + frontend sync for a feature this size. Ponytail: shortest diff.

**Rejected alternative:** Full rename to `/api/user/role-request/{upload-cv,submit}` — cleaner resource grouping but singular clashes with admin plural and breaks two frontend call sites.

### 2. Reject signature: extend to accept reviewNote; notify on both approve and reject (F2, F5)

`UserService.rejectRoleRequest(Long, Long, String reviewNote)`. Inject `NotificationService` into `UserServiceImpl`. Call `createNotification` with types `ROLE_UPGRADE_APPROVED` / `ROLE_UPGRADE_REJECTED` (note in the message for reject).

**Rationale:** Mirrors the existing `AlgorithmContributionServiceImpl.review` pattern (which already notifies on algorithm approve/reject). The DTO already maps `reviewNote`/`reviewedAt` — only the service population was missing.

### 3. Pending behavior: lock form, resubmit = new row (F3)

While a request is PENDING, the ChangeRolePage form is disabled ("under review"). After REJECTED, a Resubmit button creates a **new** `RoleUpgradeRequest` row (same upload-cv → requestUpgrade flow). No PATCH/PUT endpoint.

**Rationale:** One-active-request semantics, prevents spam, preserves audit history, and needs no new update endpoint (which would race with admin review). Ponytail: no new endpoint.

### 4. No polling (F4)

ChangeRolePage refetches on mount/submit/manual refresh only. No `setInterval`.

**Rationale:** A human admin review resolves in hours/days. Polling adds a timer + cleanup + extra requests for a slow human process — unjustified complexity.

### 5. Unified layout + hierarchical role guards (F2 frontend)

- `ProtectedRoute` becomes role-hierarchical: `admin ≥ contributor ≥ user`. A user's role tier is `{admin: [admin,contributor,user], contributor: [contributor,user], user: [user]}`. Access granted if the user's tier includes any allowed role.
- `UserLayout` NAV becomes role-aware: base user items always; contributor items (My Algorithms, Submit Algorithm) shown only when `role === 'contributor' || 'admin'`.
- `/contributor/*` routes migrate into `/user/*` (`/user/algorithms`, `/user/algorithms/new`, `/user/algorithms/:id/edit`). `ContributorLayout.jsx` deleted.
- Algorithm sub-routes guarded with `roles={['contributor','admin']}` so plain users can't reach them despite sharing the layout.
- Role badge colors: User=blue, Admin=purple, Contributor=teal.

**Rationale:** The PRD explicitly asks for a unified layout ("không tách route riêng"). The current exact-role guard is a **bug** (Contributor inheritance is unimplemented). This decision fixes both in one move. Rejecting this (keeping two layouts + cross-links) would duplicate header/nav code and violate the "unified" intent.

**Rejected alternative:** Single `/app/*` tree — cleanest URLs but largest change (every link/redirect/bookmark); disproportionate for this feature.

### 6. Test strategy: tests-after (F6)

New `UserServiceImplTest` (JUnit + Mockito, `@ExtendWith(MockitoExtension.class)`, mirrors `AlgorithmContributionServiceImplTest`). CV-serve controller test (slice). Frontend: `npm run lint` + manual QA (no unit-test framework exists in the frontend).

**Rationale:** `UserServiceImpl` has zero covering tests today; the methods we're changing need regression protection. TDD is not the repo convention. No new frontend test framework is introduced (YAGNI for this scope).

## Consequences

- **Backend:** `UserService` interface change is a breaking signature change — but `UserController` is the only caller and is updated in the same commit. No external API consumers (this is a SaaS app, not a library).
- **Frontend:** `/contributor/*` bookmarks break (redirect to `/` via the catch-all). Acceptable for an in-development app. Internal links in `AlgorithmList`/`AlgorithmEditor` must be rewritten to `/user/algorithms/...`.
- **DB:** No migration. `ddl-auto=update` already manages the `review_note`/`reviewed_at` columns (they're in the entity). If the columns don't yet exist in a deployed DB, the next app start adds them.
- **Security:** CV serve endpoint is admin-gated + path-traversal-guarded (bare-filename check + normalized-path containment check).
- **Notifications:** Two new notification types (`ROLE_UPGRADE_APPROVED`, `ROLE_UPGRADE_REJECTED`) appear in the existing notification system; no schema change (type is a free-form String).
