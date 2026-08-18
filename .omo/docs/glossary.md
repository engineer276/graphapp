# Glossary — Role-Upgrade Module

**Relates to:** `.omo/plans/role-upgrade-module-fixes.md`, `.omo/docs/adr-001-role-upgrade-api.md`

## Domain terms

- **Role Upgrade Request** — a formal request by a USER to be promoted to CONTRIBUTOR, submitted via `POST /api/user/request-upgrade` with a `reason` (free text) and `cvFilePath` (UUID filename of an uploaded PDF CV). Stored in `role_upgrade_requests` table (`RoleUpgradeRequest` entity). Has a lifecycle: PENDING → APPROVED | REJECTED.

- **UpgradeStatus** — enum `{ PENDING, APPROVED, REJECTED }` (`model/UpgradeStatus.java`). PENDING = awaiting admin review; APPROVED = admin approved, user's `role` promoted to the `requestedRole`; REJECTED = admin declined, `reviewNote` explains why.

- **reviewNote** — the free-text reason an admin enters when rejecting a request (analogous to `reviewFeedback` on `AlgorithmDefinition`). Populated only on reject. Null on pending/approved. Stored in `role_upgrade_requests.review_note`.

- **reviewedAt** — timestamp when an admin approved or rejected a request. Set in both `approveRoleRequest` and `rejectRoleRequest` (after F2). Null while PENDING.

- **reviewedBy** — the admin user's id who approved/rejected. Null while PENDING.

- **cvFilePath** — the stored filename (UUID + extension, e.g., `a1b2c3d4-....pdf`) of the uploaded CV, as returned by `POST /api/user/upload-cv`. NOT a full path — the actual disk location is `<app.upload.cv-dir>/<cvFilePath>` (default `uploads/cv/<filename>`). Bare filename by design (path-traversal defense).

- **CV** — Curriculum Vitae, uploaded as PDF (max 5MB, MIME `application/pdf`), required for a role-upgrade request. Served back to admins via `GET /api/admin/role-requests/{id}/cv` with `Content-Type: application/pdf` and `Content-Disposition: inline` (rendered in-browser, not downloaded).

## Roles

- **USER** — base role. Can manage graphs, run algorithms, request upgrade to CONTRIBUTOR. Badge color: blue (`bg-blue-100 text-blue-700`).
- **CONTRIBUTOR** — inherits all USER permissions + can submit/edit algorithms. Badge color: teal (`bg-teal-100 text-teal-700`). Promotion is via an approved Role Upgrade Request.
- **ADMIN** — full access; inherits CONTRIBUTOR + USER via role hierarchy; reviews role-upgrade requests and algorithm submissions. Badge color: purple (`bg-purple-100 text-purple-700`).

## Role hierarchy (frontend, post-F2)

- `admin` tier = `[admin, contributor, user]` — can access any guarded route.
- `contributor` tier = `[contributor, user]` — can access user + contributor routes, not admin.
- `user` tier = `[user]` — can access user routes only.
- `ProtectedRoute` grants access if the user's tier includes any role in the route's `roles` prop. This implements "CONTRIBUTOR kế thừa toàn bộ quyền USER" which was previously false in the frontend (exact-role match).

## Endpoints (post-fix)

| Method | Path | Guard | Purpose |
|---|---|---|---|
| POST | `/api/user/upload-cv` | USER | Upload PDF CV, returns `{filename}` (UUID). Unchanged. |
| POST | `/api/user/request-upgrade` | USER | Submit a new role-upgrade request (reason + cvFilePath). Unchanged. |
| GET | `/api/user/role-request` | USER (+CONTRIBUTOR via `hasAnyRole`) | Current user's latest request DTO or 404. **New.** |
| GET | `/api/admin/role-requests` | ADMIN | List PENDING requests. Unchanged. |
| POST | `/api/admin/role-requests/{id}/approve` | ADMIN | Approve → promote user's role. Unchanged (already sets reviewedAt). |
| POST | `/api/admin/role-requests/{id}/reject` | ADMIN | Reject with `{reviewNote}` body. **Changed** (was no body). |
| GET | `/api/admin/role-requests/{id}/cv` | ADMIN | Serve CV PDF inline. **New.** |

## Notification types (new)

- `ROLE_UPGRADE_APPROVED` — created on approve. Message: "Your request to become CONTRIBUTOR has been approved."
- `ROLE_UPGRADE_REJECTED` — created on reject. Message: "Your request to become CONTRIBUTOR was rejected. Reason: <reviewNote>" (or no reason suffix if note is blank).

## Frontend routes (post-F2)

| Path | Guard | Component |
|---|---|---|
| `/user/graphs` | user, contributor | GraphList |
| `/user/graphs/new` | user, contributor | GraphBuilder |
| `/user/graphs/:id` | user, contributor | GraphViewer |
| `/user/history` | user, contributor | GraphHistory |
| `/user/algorithms` | contributor, admin | AlgorithmList |
| `/user/algorithms/new` | contributor, admin | AlgorithmEditor |
| `/user/algorithms/:id/edit` | contributor, admin | AlgorithmEditor |
| `/user/change-role` | user | ChangeRolePage |
| `/user/profile` | user, contributor, admin | ProfilePage |
| `/admin/*` | admin | AdminLayout + children |

`/contributor/*` routes are **removed**; `ContributorLayout.jsx` is deleted.
