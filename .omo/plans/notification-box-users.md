# notification-box-users - Work Plan

## TL;DR (For humans)

**What you'll get:** Trang Notifications có tab bar filter ("Tất cả" | "Algorithm đã approve" | "Chưa đọc"), nút "Thử ngay" trên notification ALGORITHM_APPROVED, dialog chọn graph responsive (modal desktop / full-sheet mobile), navigate đến GraphViewer với algorithm pre-select.

**Why this approach:** Frontend only — dùng notification type `ALGORITHM_APPROVED` + Zustand store + API endpoints hiện tại. Không cần backend changes.

**What it will NOT do:** No new notification types, no backend logic, no new API endpoints.

**Effort:** Short
**Risk:** Low — 4 files, ~120 lines total
**Decisions to sanity-check:** Tab filter approach, responsive modal/sheet pattern

Your next move: Run `$start-work` to execute this plan.

---

> TL;DR (machine): Short effort, low risk. Frontend-only: tab filter + "Try it" button + graph selection dialog on Notifications page.

## Scope
### Must have
- Tab bar filter on Notifications page: "Tất cả" | "Algorithm đã approve" | "Chưa đọc"
- "Thử ngay" button on ALGORITHM_APPROVED notification cards
- Mark as read on both click notification item and click "Thử ngay"
- Graph selection dialog: list user's graphs + "Tạo graph mới" button
- Responsive: modal on desktop, full-sheet on mobile
- Navigate to `/user/graphs/:id` with algorithm pre-selected in dropdown

### Must NOT have (guardrails, anti-slop, scope boundaries)
- No new notification types (use existing `ALGORITHM_APPROVED`)
- No backend changes (NotificationService, NotificationController)
- No new API endpoints
- No search/filter bar in graph dialog (keep simple)
- No auto-run algorithm after selection (pre-select only)
- No confirmation dialog before navigation

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: none (frontend visual change; QA via `npm run build`)
- Evidence: .omo/evidence/ulw/<session>/<goalId>/a<attempt>/task-<N>-notification-box-users.<ext>

## Execution strategy
### Parallel execution waves
> Target 5-8 todos per wave. Fewer than 3 (except the final) means you under-split.

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1 | None | 2 | None |
| 2 | 1 | 3 | None |
| 3 | 2 | F1-F3 | None |

## Todos
> Implementation + Test = ONE todo. Never separate.

- [x] 1. Add tab bar filter to Notifications.jsx
  What to do / Must NOT do: In `Notifications.jsx`, add `activeTab` state (`'all'` | `'approved'` | `'unread'`). Add tab bar with 3 tabs. Filter `notifications` array based on `activeTab`: `'all'` = show all, `'approved'` = filter `n.type === 'ALGORITHM_APPROVED'`, `'unread'` = filter `!n.read`. Style active tab with `bg-primary-600 text-white`, inactive with `bg-gray-100 text-gray-600`. Place tab bar between header and notification list. Do NOT change notification card layout yet.
  Parallelization: Wave 1 | Blocked by: None | Blocks: 2
  References (executor has NO interview context - be exhaustive): frontend/src/pages/Notifications.jsx:20-99 (full component), frontend/src/store/notificationStore.js (notifications array structure), frontend/src/components/NotificationBell.jsx:13-18 (NOTIFICATION_ICONS map for type reference)
  Acceptance criteria (agent-executed): `npm run build` succeeds; tabs render correctly; filtering works
  QA scenarios (name the exact tool + invocation): happy: `npm run build` in `frontend/`, failure: check no JSX errors
  Commit: Y | feat(ui): add tab bar filter to Notifications page

- [x] 2. Add "Thử ngay" button + graph selection dialog
  What to do / Must NOT do: In `Notifications.jsx`:
  (A) Add "Thử ngay" button to notification cards where `n.type === 'ALGORITHM_APPROVED'`. Button: `bg-primary-600 text-white px-3 py-1 rounded text-sm`. On click: mark as read + open graph dialog.
  (B) Create `GraphSelectionDialog` component (inline or separate file): responsive modal (desktop) / full-sheet (mobile). Fetch user's graphs from API (`/user/graphs`). Show list with graph name + type badge. "Tạo graph mới" button links to `/user/graphs/new`. On select: navigate to `/user/graphs/:id` with `?algorithm=<relatedId>` query param.
  (C) Use `useMediaQuery` or window width check for responsive behavior: `max-width: 768px` → full-sheet, else modal.
  Do NOT auto-run algorithm. Do NOT add search/filter to dialog.
  Parallelization: Wave 2 | Blocked by: 1 | Blocks: 3
  References (executor has NO interview context - be exhaustive): frontend/src/pages/Notifications.jsx:68-96 (notification card layout), frontend/src/services/api.js (API endpoints for graphs), frontend/src/pages/User/GraphList.jsx (graph list pattern), frontend/src/pages/User/GraphViewer.jsx:36-40 (algorithmResult structure)
  Acceptance criteria (agent-executed): `npm run build` succeeds; "Thử ngay" button appears on ALGORITHM_APPROVED notifications; dialog opens with graph list
  QA scenarios (name the exact tool + invocation): happy: `npm run build` in `frontend/`, failure: check no build errors
  Commit: Y | feat(ui): add "Try it" button and graph selection dialog

- [x] 3. Wire navigation + mark-as-read logic
  What to do / Must NOT do: In `Notifications.jsx`:
  (A) On click notification item: call `markAsRead(n.id)` + navigate if `n.relatedId` exists (existing logic, verify it works with tab filter).
  (B) On click "Thử ngay": call `markAsRead(n.id)` + open graph dialog.
  (C) On select graph in dialog: navigate to `/user/graphs/:id?algorithm=${n.relatedId}`.
  (D) On GraphViewer page: read `algorithmId` from query param, pre-select in algorithm dropdown (if AlgorithmPanel supports it — check if prop exists, if not skip pre-select and just navigate).
  Do NOT add new Zustand actions. Do NOT change backend.
  Parallelization: Wave 3 | Blocked by: 2 | Blocks: F1-F3
  References (executor has NO interview context - be exhaustive): frontend/src/pages/Notifications.jsx:28-35 (existing handleClick), frontend/src/pages/User/GraphViewer.jsx:1-40 (params + state), frontend/src/components/AlgorithmPanel.jsx (check if pre-select prop exists)
  Acceptance criteria (agent-executed): `npm run build` succeeds; click notification marks read; click "Thử ngay" opens dialog; select graph navigates correctly
  QA scenarios (name the exact tool + invocation): happy: `npm run build` in `frontend/`, failure: check no build errors
  Commit: Y | feat(ui): wire navigation and mark-as-read logic

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit — verify all changes match scope IN, no scope OUT violations
- [x] F2. Code quality review — verify code follows existing patterns (Tailwind, Zustand, lucide-react icons)
- [x] F3. Real manual QA — run `npm run build` in `frontend/` to verify no build errors

## Commit strategy
1. feat(ui): add tab bar filter to Notifications page
2. feat(ui): add "Try it" button and graph selection dialog
3. feat(ui): wire navigation and mark-as-read logic

## Success criteria
- `npm run build` passes in `frontend/`
- Tab bar filters notifications correctly (All / Approved / Unread)
- "Thử ngay" button appears on ALGORITHM_APPROVED notifications
- Graph selection dialog is responsive (modal desktop, full-sheet mobile)
- Click "Thử ngay" → select graph → navigate to GraphViewer with algorithm pre-selected
- Notification marked as read on both item click and "Thử ngay" click
