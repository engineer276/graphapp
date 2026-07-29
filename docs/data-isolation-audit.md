# Data Isolation Audit

Audit date: 2026-07-29

## Endpoint Audit

### ContributionController (`/api/contributor/algorithms`) — `@PreAuthorize("hasRole('CONTRIBUTOR')")`

| # | Method | Path | Access | Data Scope | Ownership Check | Concerns |
|---|--------|------|--------|------------|----------------|----------|
| 1 | POST | `/` | CONTRIBUTOR | `submittedBy` from auth (fixed) | ✅ `currentUserId()` overrides request | None — now derives from JWT context |
| 2 | POST | `/draft` | CONTRIBUTOR | `submittedBy` from auth (fixed) | ✅ `currentUserId()` overrides request | None |
| 3 | GET | `/{id}` | CONTRIBUTOR | Owner only (fixed) | ✅ Ownership check added | None |
| 4 | GET | `/` | CONTRIBUTOR | Owner only (fixed) | ✅ `findBySubmittedBy(currentUserId())` | None |
| 5 | PUT | `/{id}` | CONTRIBUTOR | Owner only (fixed) | ✅ Ownership check added | None |
| 6 | DELETE | `/{id}` | CONTRIBUTOR | Owner only (fixed) | ✅ Ownership check added | None |
| 7 | POST | `/{id}/run-tests` | CONTRIBUTOR | Owner only (fixed) | ✅ Ownership check added | None |

### AdminDashboardController (`/api/admin`) — `@PreAuthorize("hasRole('ADMIN')")`

| # | Method | Path | Access | Data Scope | Ownership Check | Concerns |
|---|--------|------|--------|------------|----------------|----------|
| 1 | GET | `/dashboard` | ADMIN | Aggregate (all) | N/A — admin sees all | None |
| 2 | GET | `/stats` | ADMIN | Aggregate (all) | N/A — admin sees all | None |
| 3 | GET | `/stats/algorithm-submissions` | ADMIN | Aggregate (all) | N/A — admin sees all | None |
| 4 | GET | `/approvals` | ADMIN | All by status (unfiltered) | N/A — admin review queue | None |
| 5 | GET | `/approvals/{id}` | ADMIN | Any single algorithm | N/A — admin bypasses ownership | None |
| 6 | POST | `/approvals/{id}/review` | ADMIN | Any single algorithm | N/A — admin review action | None |

## Changes Applied

### AlgorithmDefinitionRepository
- Added `findBySubmittedBy(Long submittedBy)` query method.

### AlgorithmContributionServiceImpl
- Added `AuthService` dependency for user resolution from security context.
- Added `currentUserId()` helper — resolves user ID from JWT email (same pattern as `GraphService`).
- Added `isAdmin()` helper — checks `ROLE_ADMIN` authority for admin bypass.
- **submit() / saveDraft()**: Override `request.setSubmittedBy(currentUserId())` so the `submittedBy` field is always derived from the authenticated user, not the request body.
- **getDetail()**: Contributor can only view own algorithms; admin bypasses the check.
- **listMine()**: Now properly filters by `currentUserId()` instead of returning all records.
- **update()**: Ownership check before allowing update.
- **delete()**: Ownership check before allowing delete.
- **runTests()**: Ownership check before allowing test execution.

## Decision: `submittedBy` as Workspace Identifier

**No new `workspaceId` field is needed.** The existing `submittedBy` (Long userId) already identifies the owning user for data isolation purposes:

- **Contributor scope**: `algorithm.getSubmittedBy().equals(currentUserId())` is the isolation predicate.
- **Admin scope**: No filtering — admin sees everything.
- **No multi-tenant workspace abstraction** is required at this stage because:
  1. All data is owned by individual users (not teams/workspaces).
  2. The only roles are CONTRIBUTOR (user-owned) and ADMIN (global).
  3. Adding a `workspaceId` would duplicate `submittedBy` without adding separation granularity.

If multi-user workspaces are needed in the future, `submittedBy` can serve as the creator/owner reference, and a join table (workspace_members) can model group access without changing the existing isolation predicate.
