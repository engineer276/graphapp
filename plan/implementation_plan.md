# Implementation Plan — GraphGen Studio Bug Fixes & Features

> **Scope:** 9 issues across Contributor, Admin, and User roles.
> **Priority ordering:** Blocking bugs first → feature enhancements after.
> **Convention compliance:** All proposals follow CLAUDE.md (surgical changes, simplicity first, goal-driven) and DESIGN.md (Berkeley Mono typography, 4px radius, cream/ink palette, Tailwind CSS).

---

## Priority Map

| Priority | Issue | Type | Rationale |
|---|---|---|---|
| P0 | 3a — Registration broken | Bug | Blocks new user onboarding entirely |
| P0 | 1c — Save Draft fails | Bug | Blocks contributor workflow (can't persist work) |
| P0 | 1b — Run Tests always fails | Bug | Blocks contributor test execution |
| P1 | 2b — UI doesn't update (must F5) | Bug | Degrades UX for all Admin + Contributor flows |
| P1 | 2c — Blurry font in Admin code view | Bug | Readability issue for Admin review |
| P2 | 1a — Testcase editor upgrade | Feature | UX improvement for contributors |
| P2 | 3b — "Upgrade to Contributor" button | Feature | Missing UI for existing backend endpoint |
| P3 | 1d — Visualization in Contributor testcase | Feature | New feature — graph preview for test data |
| P3 | 2a — Sync Admin form with Contributor | Feature | Depends on 1d, 1a, 2c |
| P3 | 3c — User graph visualization | Feature | Already works — verify & polish only |

---

## P0-1: Registration broken (Issue 3a)

### Root Cause

**Backend returns wrong response type on registration.**

The [`AuthController.register()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/AuthController.java#L29-L32) calls `authService.register()` which returns a `UserDTO` — **no JWT token**. But the frontend [`authStore.register()`](file:///d:/graphappbackup/graphapp/frontend/src/store/authStore.js#L82-L94) destructures `{ token, ...rest }` from the response, expecting an `AuthResponse` with a token. Since `token` is `undefined`, `userFromToken()` fails silently, leaving the user in a broken auth state.

```
Frontend expects:  { token: "jwt...", user: { id, email, role, ... } }
Backend returns:   { id, email, username, displayName, role, status, ... }
```

### Proposed Fix

Change `AuthService.register()` to return `AuthResponse` (same as `login()`), including a generated JWT token. This gives auto-login after registration.

### Files to Modify

| File | Change |
|---|---|
| [`AuthService.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/AuthService.java#L46-L68) | Change return type from `UserDTO` to `AuthResponse`, generate token with `jwtService.generateToken(saved)` |
| [`AuthController.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/AuthController.java#L29-L32) | Change return type from `ResponseEntity<UserDTO>` to `ResponseEntity<AuthResponse>` |

No frontend changes needed — the frontend already expects `AuthResponse` format.

### Risks & Testing

- **Risk:** Existing tests for `AuthService.register()` may assert on `UserDTO` return type.
- **Test:** Register a new user via the form → verify auto-redirect to `/user/graphs`, verify JWT is stored in localStorage, verify the user can access protected routes.
- **Skill:** `diagnosing-bugs` (Phase 5 — fix + regression test).

---

## P0-2: Save Draft fails (Issue 1c)

### Root Cause

**Missing required DB field in entity builder.**

The [`AlgorithmDefinition`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/model/AlgorithmDefinition.java#L28-L30) entity has `@Column(name = "source", nullable = false)` of type `AlgorithmSource`. But [`AlgorithmContributionServiceImpl.toEntity()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java#L114-L127) **never sets this field**. On `save()`, Hibernate throws a `NOT NULL` constraint violation.

```java
// toEntity() builds AlgorithmDefinition but NEVER sets:
//   .source(AlgorithmSource.CONTRIBUTED)   ← MISSING
```

### Proposed Fix

Add `.source(AlgorithmSource.CONTRIBUTED)` to the builder in `toEntity()`. All contributor-submitted algorithms are `CONTRIBUTED` by definition.

### Files to Modify

| File | Change |
|---|---|
| [`AlgorithmContributionServiceImpl.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java#L114-L127) | Add `.source(AlgorithmSource.CONTRIBUTED)` to the `toEntity()` builder |

### Risks & Testing

- **Risk:** Minimal — single line addition.
- **Test:** Create a new algorithm → click "Save Draft" → verify it appears in the Draft tab of AlgorithmList. Verify DB row has `source = 'CONTRIBUTED'`.
- **Skill:** `diagnosing-bugs` (Phase 5).

---

## P0-3: Run Tests always fails (Issue 1b)

### Root Cause

**`runTests()` is a hardcoded stub.**

[`AlgorithmContributionServiceImpl.runTests()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java#L86-L95) always returns `allPassed: false` with message "Test execution requires the Docker sandbox (Phase 2) and is not available yet." It never calls the real execution infrastructure.

The real infrastructure **already exists** and is functional:
- [`TestCaseRunner.runTests()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/TestCaseRunner.java#L28-L67) — runs test cases against code using Docker
- [`CodeExecutionService.execute()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/execution/CodeExecutionService.java#L28-L104) — Docker sandbox execution with timeout/memory limits

**Additional data gap:** The `AlgorithmDefinition` entity has `language` and `sourceCode` fields, but:
1. The frontend doesn't send `language` in the payload (the `buildPayload()` in [AlgorithmEditor.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L89-L98) omits it)
2. `toEntity()` maps `processingLogic` but not to `sourceCode` — they're separate fields

### Proposed Fix

**Backend:**
1. Wire `runTests()` to call `TestCaseRunner` instead of returning the stub
2. Map `processingLogic` to `sourceCode` in `toEntity()` (or use `processingLogic` as the code field)
3. Add `language` to `AlgorithmSubmitRequest` DTO
4. Persist `language` in `toEntity()` and `update()`
5. Convert frontend test-case JSON to `TestCase` model objects in the service

**Frontend:**
1. Add `language` to `buildPayload()` in `AlgorithmEditor.jsx`

### Files to Modify

| File | Change |
|---|---|
| [`AlgorithmContributionServiceImpl.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java#L86-L95) | Replace stub `runTests()` with call to `TestCaseRunner`; map `processingLogic` → `sourceCode`; persist `language` |
| [`AlgorithmSubmitRequest.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/dto/AlgorithmSubmitRequest.java) | Add `private Language language;` field |
| [`AlgorithmEditor.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L89-L98) | Add `language` to `buildPayload()` |
| [`ContributionController.java`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/ContributionController.java#L56-L60) | Possibly adjust `runTests` endpoint to accept test cases with language context |

### Risks & Testing

- **Risk:** Docker must be running and sandbox images built (`docker compose --profile sandbox build`). When Docker is unavailable, `CodeExecutionService` already returns a graceful error (`"Docker is not available on this host"`).
- **Risk:** Test case format mismatch between frontend JSON and backend `TestCase` model — need careful mapping.
- **Test:** Submit algorithm with code → add test case with valid input/output → Run Tests → verify passes when code is correct, fails when code is wrong. Test with Docker unavailable to verify graceful error message.
- **Skill:** `diagnosing-bugs` (full loop), `tdd` for regression test.

---

## P1-1: UI doesn't update without F5 (Issue 2b)

### Root Cause

**No state refetch after mutations. The app uses local `useState` + one-time `useEffect` fetches.**

The project does NOT use React Query or SWR. State management is:
- **Zustand** for auth (`authStore.js`) and graph data (`graphStore.js`)
- **Local `useState` + `useEffect`** for all page-level data

Pattern in [`AlgorithmList.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmList.jsx#L30-L42):
```jsx
const load = () => { contributionAPI.listMine().then(res => setItems(res.data)); };
useEffect(load, []);  // Fetches ONCE on mount — never refetches
```

After mutations (save/delete/approve), pages navigate away or show toast, but when navigating back, the `useEffect(load, [])` doesn't re-run because the component was already mounted or React Router cached the component.

Similar pattern in Admin pages: [`AlgorithmApproval.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmApproval.jsx), [`UserManagement.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/UserManagement.jsx), [`Dashboard.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/Dashboard.jsx).

### Proposed Fix

**Minimal approach (per CLAUDE.md — simplicity first):** Don't add React Query (new dependency). Instead:

1. **Re-fetch on navigation:** Change `useEffect(load, [])` to include a dependency that changes on each visit. Use `useLocation().key` from React Router (changes on every navigation):
   ```jsx
   const { key } = useLocation();
   useEffect(load, [key]);
   ```

2. **Refetch after mutations:** After save/delete/update operations, call the parent's `load()` function or use a callback to trigger refetch. Some pages already navigate away (`navigate('/contributor/algorithms')`), which will trigger the `key` change fix.

3. **For pages that stay mounted:** After inline mutations (e.g., approve/reject in admin), call the fetch function again in the `.then()` handler.

### Files to Modify

| File | Change |
|---|---|
| [`AlgorithmList.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmList.jsx) | Add `useLocation().key` dependency to `useEffect` |
| [`AlgorithmApproval.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmApproval.jsx) | Same pattern + refetch after review action |
| [`UserManagement.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/UserManagement.jsx) | Same pattern + refetch after role/status change |
| [`Dashboard.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/Dashboard.jsx) | Add `useLocation().key` dependency |
| [`GraphList.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/User/GraphList.jsx) | Same pattern |
| [`GraphHistory.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/User/GraphHistory.jsx) | Same pattern |

### Risks & Testing

- **Risk:** Over-fetching if navigating rapidly. Mitigated by the fact that fetches are cheap GET requests.
- **Test:** Navigate to list → create/edit item → navigate back → verify list shows updated data without F5.
- **Skill:** `implement` — mechanical change across multiple files.

---

## P1-2: Blurry font in Admin code view (Issue 2c)

### Root Cause

**Admin uses `react-simple-code-editor` + Prism.js, which renders via textarea overlay on `<pre>` — known to produce blurry text due to subpixel rendering and CSS layering.**

[`AlgorithmReviewDetail.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmReviewDetail.jsx#L123-L135) uses:
```jsx
import Editor from 'react-simple-code-editor';
import Prism from 'prismjs';
// renders via <textarea> overlay → blurry
```

The Contributor page uses `@monaco-editor/react` which renders cleanly via canvas.

### Proposed Fix

Replace `react-simple-code-editor` + Prism.js with `@monaco-editor/react` (read-only mode) in the Admin review page. Monaco is already installed and used on the Contributor side.

```jsx
import Editor from '@monaco-editor/react';
<Editor
  height="320px"
  language="java"
  value={algo.processingLogic || ''}
  theme="vs-dark"
  options={{
    readOnly: true,
    minimap: { enabled: false },
    fontSize: 14,
    fontFamily: 'JetBrains Mono, monospace'
  }}
/>
```

### Files to Modify

| File | Change |
|---|---|
| [`AlgorithmReviewDetail.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmReviewDetail.jsx#L3-L4) | Replace `react-simple-code-editor` + Prism imports with `@monaco-editor/react`; update the Processing Logic tab render |

**Optional cleanup:** Remove `react-simple-code-editor` and `prismjs` from `package.json` if no other file uses them.

### Risks & Testing

- **Risk:** Monaco is heavier than react-simple-code-editor, but it's already loaded for the Contributor page (same bundle).
- **Test:** Open Admin → Approvals → click an algorithm → Processing Logic tab → verify code renders crisp and readable.
- **Skill:** `implement` — surgical replacement.

---

## P2-1: Testcase editor upgrade (Issue 1a)

### Root Cause

**Testcase input/output use plain `<textarea>` without syntax highlighting or JSON validation.**

In [`AlgorithmEditor.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L293-L324), test cases render as:
```jsx
<textarea className="input-field mt-1 w-full font-mono text-xs" rows={3} ... />
```

### Proposed Fix

Create a reusable `JsonEditor` component wrapping `@monaco-editor/react` with `language="json"`. This provides:
- JSON syntax highlighting
- Auto-formatting (Shift+Alt+F)
- Real-time JSON validation with error squiggles
- Consistent look with the code implementation editor

Component spec:
```jsx
// components/JsonEditor.jsx
<Editor
  height={height || "120px"}
  language="json"
  value={value}
  onChange={onChange}
  theme="vs-dark"
  options={{
    minimap: { enabled: false },
    fontSize: 13,
    fontFamily: 'JetBrains Mono, monospace',
    lineNumbers: 'off',
    scrollBeyondLastLine: false,
    wordWrap: 'on',
    formatOnPaste: true,
    automaticLayout: true,
  }}
/>
```

Add a "Format" button below each editor that calls Monaco's `editor.getAction('editor.action.formatDocument').run()`.

### Files to Create/Modify

| File | Change |
|---|---|
| **[NEW]** `frontend/src/components/JsonEditor.jsx` | Reusable Monaco JSON editor wrapper |
| [`AlgorithmEditor.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L293-L324) | Replace `<textarea>` for input/output with `<JsonEditor>` |

### Risks & Testing

- **Risk:** Multiple Monaco instances on one page may increase memory usage. Mitigated by small editor heights (120px) and Monaco's lazy loading.
- **Test:** Open algorithm editor → type invalid JSON in testcase input → verify red squiggles appear. Paste valid JSON → verify formatting works.
- **Skill:** `implement`, `frontend-design` for consistent styling.

---

## P2-2: "Upgrade to Contributor" button (Issue 3b)

### Root Cause

**Backend endpoint exists but frontend UI is missing.**

The backend already has:
- [`UserProfileController.requestUpgrade()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/UserProfileController.java#L31-L48) at `POST /api/user/request-upgrade`
- [`RoleUpgradeRequest`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/model/RoleUpgradeRequest.java) entity with `PENDING`/`APPROVED`/`REJECTED` statuses
- [`UserServiceImpl.listRoleRequests()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/UserServiceImpl.java#L79-L83), [`approveRoleRequest()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/UserServiceImpl.java#L86-L101), [`rejectRoleRequest()`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/UserServiceImpl.java#L104-L114)
- [`UserController`](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/UserController.java#L71-L86) admin endpoints for listing/approving/rejecting
- [`api.js`](file:///d:/graphappbackup/graphapp/frontend/src/services/api.js#L65-L68) already has `userAPI.listRoleRequests()`, `approveRoleRequest()`, `rejectRoleRequest()`

Missing: **Frontend UI** — a button in the User's Header dropdown and an Admin page/section to review upgrade requests.

### Proposed Fix

**User side:**
1. Add "Become Contributor" button to the avatar dropdown in [`Header.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/components/Header.jsx) — visible only when `user.role === 'user'`
2. On click, show a small modal/prompt asking for a reason, then call `POST /api/user/request-upgrade`
3. Add the API call to `api.js` (or use the existing `userAPI`)

**Admin side:**
1. Add a "Role Requests" section/tab in the Admin area (e.g., in UserManagement or as a new sub-page)
2. List pending role upgrade requests with approve/reject buttons
3. The API endpoints already exist in `userAPI`

**Post-approval flow:**
- After admin approves, the user's role changes to `CONTRIBUTOR` in the DB
- The user needs to re-login (or we refresh the token) to get the new role in the JWT
- Show a toast/notification to the user on next login

### Files to Create/Modify

| File | Change |
|---|---|
| [`Header.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/components/Header.jsx#L106-L124) | Add "Become Contributor" menu item for `role === 'user'` |
| [`api.js`](file:///d:/graphappbackup/graphapp/frontend/src/services/api.js) | Add `requestUpgrade(reason)` → `POST /api/user/request-upgrade` |
| **[NEW]** `frontend/src/pages/Admin/RoleRequests.jsx` (or section in `UserManagement.jsx`) | List pending role upgrade requests, approve/reject UI |
| [`AdminLayout.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AdminLayout.jsx) | Add route for role requests page |
| [`App.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/App.jsx) | Add route for role requests |

### Risks & Testing

- **Risk:** After approval, the user's JWT still has the old role until they re-login. Need to handle this gracefully (show "role updated, please re-login" message, or refresh the token).
- **Risk:** Duplicate requests — user clicks "Become Contributor" multiple times. Backend should check for existing PENDING request.
- **Test:** As User → click "Become Contributor" → verify request appears in Admin → approve → verify user can log in as Contributor.
- **Skill:** `implement` (vertical slice: DB → API → UI).

---

## P3-1: Visualization in Contributor testcase (Issue 1d)

### Root Cause

**No visualization exists in the Contributor's algorithm editor page.**

The project already has a mature [`GraphCanvas`](file:///d:/graphappbackup/graphapp/frontend/src/components/GraphCanvas.jsx) component built on `cytoscape` + `react-cytoscapejs` + D3 glow overlays. It supports zoom/pan/drag, algorithm path highlighting, MST edge highlighting, step-by-step playback, and multiple layouts. It is already used in the User's [`GraphViewer`](file:///d:/graphappbackup/graphapp/frontend/src/pages/User/GraphViewer.jsx).

### Proposed Fix

Add a graph visualization panel to `AlgorithmEditor.jsx` that:
1. **Parses testcase input JSON** to extract `vertices` and `edges`
2. **Renders a `GraphCanvas`** showing the graph from the testcase
3. **After test execution**, if the output contains `path` or similar result data, overlays it on the graph

Implementation:
- Add a collapsible "Preview Graph" section below each test case
- Parse `testCases[i].input` as JSON → extract `{ vertices, edges }` → convert to the format `GraphCanvas` expects
- Add a toggle to show/hide visualization
- If test results include path data, pass it as `highlightPath` to `GraphCanvas`

### Files to Create/Modify

| File | Change |
|---|---|
| **[NEW]** `frontend/src/components/TestCaseVisualizer.jsx` | Component that parses test case JSON input and renders a `GraphCanvas` preview |
| [`AlgorithmEditor.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/AlgorithmEditor.jsx#L285-L342) | Import and render `TestCaseVisualizer` in the test cases section |

### Risks & Testing

- **Risk:** Input JSON might not always contain graph data (some algorithms may have non-graph inputs). The visualizer should gracefully handle unparseable inputs.
- **Risk:** Multiple `GraphCanvas` instances (one per test case) could be heavy. Use lazy rendering (only render for expanded/selected test case).
- **Test:** Add a test case with valid graph JSON → verify graph renders with correct nodes/edges. Run test → verify result path is highlighted on the graph.
- **Skill:** `frontend-design` (layout), `implement`.

---

## P3-2: Sync Admin form with Contributor (Issue 2a)

### Root Cause

The Admin's [`AlgorithmReviewDetail.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmReviewDetail.jsx) is a separate implementation from the Contributor's editor, with different components and missing features:
- Uses `react-simple-code-editor` instead of Monaco (fixed by P1-2)
- Visualization tab shows "Live Preview chưa khả dụng" placeholder
- No testcase visualization
- Input Parameters tab doesn't match the contributor form

### Proposed Fix

After completing P1-2 (Monaco), P2-1 (JsonEditor), and P3-1 (TestCaseVisualizer):

1. Add `TestCaseVisualizer` to the Visualization tab in `AlgorithmReviewDetail.jsx`
2. If the algorithm has `testCases` stored, render them with `JsonEditor` (read-only) and visualization
3. Use the same `JsonEditor` component for displaying test case data
4. Ensure all algorithm fields from the `AlgorithmDefinitionDTO` are displayed

### Files to Modify

| File | Change |
|---|---|
| [`AlgorithmReviewDetail.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmReviewDetail.jsx#L137-L139) | Replace Visualization placeholder with `TestCaseVisualizer`; add test case display with `JsonEditor` (read-only); ensure all DTO fields are shown |

### Risks & Testing

- **Depends on:** P1-2, P2-1, P3-1 (must be completed first).
- **Test:** Admin views an algorithm → verify all fields match what the contributor submitted. Verify visualization renders correctly. Verify code displays without blur.
- **Skill:** `implement`.

---

## P3-3: User graph visualization (Issue 3c)

### Root Cause

**Already implemented.** The User's [`GraphViewer.jsx`](file:///d:/graphappbackup/graphapp/frontend/src/pages/User/GraphViewer.jsx) already uses the full `GraphCanvas` component with:
- Cytoscape rendering
- Algorithm path highlighting
- MST edge highlighting
- Playback controls
- Step-by-step animation
- Zoom/pan/drag controls

### Proposed Fix

**Verify and polish only.** No major changes needed. Possible polish:
1. Verify `GraphCanvas` renders correctly for all graph types (directed/undirected, weighted/unweighted)
2. Verify all algorithm result types (path, MST, coloring, community) display correctly
3. Test zoom/pan/drag responsiveness
4. Check mobile responsiveness of the graph viewer

### Files to Modify

| File | Change |
|---|---|
| None expected | Verify existing implementation works correctly |

### Risks & Testing

- **Test:** Create a graph → run each algorithm type → verify visualization displays correctly with animation.
- **Skill:** `code-review` (verify existing implementation).

---

## Skill-to-Issue Mapping

| Skill | Issues |
|---|---|
| `diagnosing-bugs` | P0-1 (registration), P0-2 (save draft), P0-3 (run tests) |
| `implement` | All issues — vertical-slice implementation |
| `tdd` | P0-3 (run tests needs regression test), P0-1 (registration needs test) |
| `frontend-design` | P2-1 (JsonEditor UI), P3-1 (TestCaseVisualizer layout) |
| `codebase-design` | P0-3 (TestCaseRunner wiring — module interface design) |
| `code-review` | P3-3 (verify existing User visualization) |

---

## Execution Order (Dependency Graph)

```
P0-1 (Registration)  ─────────────────────────┐
P0-2 (Save Draft)  ───────────────────────────┤
P0-3 (Run Tests)  ────────────────────────────┤
                                               ├─── All P0 can run in parallel
P1-1 (UI refetch) ────────────────────────────┤
P1-2 (Blurry font → Monaco)  ─────────┐      │
                                       │      │
P2-1 (JsonEditor component)  ─────────┤      │
P2-2 (Upgrade to Contributor)  ───────┤      │
                                       │      │
P3-1 (TestCaseVisualizer)  ────────── depends on P2-1
P3-2 (Admin sync)  ────────────────── depends on P1-2, P2-1, P3-1
P3-3 (User viz)  ──────────────────── independent (verify only)
```

---

## Summary of All Files

### Backend — Modify

| # | File | Issues |
|---|---|---|
| 1 | `src/.../service/AuthService.java` | P0-1 |
| 2 | `src/.../controller/AuthController.java` | P0-1 |
| 3 | `src/.../service/AlgorithmContributionServiceImpl.java` | P0-2, P0-3 |
| 4 | `src/.../dto/AlgorithmSubmitRequest.java` | P0-3 |

### Frontend — Modify

| # | File | Issues |
|---|---|---|
| 5 | `frontend/src/pages/Contributor/AlgorithmEditor.jsx` | P0-3, P2-1, P3-1 |
| 6 | `frontend/src/pages/Admin/AlgorithmReviewDetail.jsx` | P1-2, P3-2 |
| 7 | `frontend/src/pages/Contributor/AlgorithmList.jsx` | P1-1 |
| 8 | `frontend/src/pages/Admin/AlgorithmApproval.jsx` | P1-1 |
| 9 | `frontend/src/pages/Admin/UserManagement.jsx` | P1-1 |
| 10 | `frontend/src/pages/Admin/Dashboard.jsx` | P1-1 |
| 11 | `frontend/src/pages/User/GraphList.jsx` | P1-1 |
| 12 | `frontend/src/pages/User/GraphHistory.jsx` | P1-1 |
| 13 | `frontend/src/components/Header.jsx` | P2-2 |
| 14 | `frontend/src/services/api.js` | P2-2 |
| 15 | `frontend/src/pages/Admin/AdminLayout.jsx` | P2-2 |
| 16 | `frontend/src/App.jsx` | P2-2 |

### Frontend — New Files

| # | File | Issues |
|---|---|---|
| 17 | `frontend/src/components/JsonEditor.jsx` | P2-1, P3-2 |
| 18 | `frontend/src/components/TestCaseVisualizer.jsx` | P3-1, P3-2 |
| 19 | `frontend/src/pages/Admin/RoleRequests.jsx` | P2-2 |

### No Changes Needed

| File | Reason |
|---|---|
| `GraphCanvas.jsx` | Already complete — reuse as-is |
| `GraphViewer.jsx` | Already complete — verify only |
| `CodeExecutionService.java` | Already functional — just wire it |
| `TestCaseRunner.java` | Already functional — just wire it |
