# Full-Stack Graph Algorithm System Overhaul

Rebuild the entire Graph Algorithm System: backend auth + role-based security, Docker sandbox code execution, 3 separate role-based frontend layouts (Admin/User/Contributor), Cytoscape.js graph visualization with step-by-step playback, and full API restructuring.

## User Review Required

> [!IMPORTANT]
> This is a **massive overhaul** touching every layer (DB schema, backend API, frontend routing/pages, Docker config). Estimated ~80+ files to create/modify. Recommend implementing in **5 phases** (each independently testable).

> [!WARNING]
> **Breaking changes**: All existing frontend pages and API endpoints will be restructured. Existing data in the `graphs` and `algorithm_definitions` tables will need migration (adding `user_id` foreign key to graphs, new fields to algorithms).

> [!CAUTION]
> **Docker-in-Docker**: The code execution sandbox requires the backend container to have access to the Docker socket. This has security implications in production. For development, we'll mount `/var/run/docker.sock`.

## Open Questions

> [!IMPORTANT]
> **Q1**: Contributor's landing page — should Contributors ALSO have access to User features (create/view graphs, run algorithms)? Currently decided: strictly separate. But this means Contributors can only submit algorithms, not test them on real graphs in the app. Confirm this is intended.

> [!IMPORTANT]
> **Q2**: Admin account seed — the plan creates a default admin via `data.sql`. Default credentials will be `admin@graphapp.com` / `Admin@123`. Should we use different credentials?

---

## Phase 1: Authentication & Authorization (Backend)

Foundation layer — Spring Security + JWT + new DB tables. No frontend changes yet (test via Postman/Swagger).

### Database Schema Changes

#### [MODIFY] [User.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/model/User.java)
- Add `password` field (String, bcrypt hash)
- Add `username` field (unique, for display)
- Keep existing `email`, `displayName`, `role`, `status`, `createdAt`, `lastActiveAt`

#### [NEW] ActivityLog.java
`src/main/java/com/graphapp/model/ActivityLog.java`
```
ActivityLog: id, userId, action (enum), entityType, entityId, details (JSON), createdAt
```
Actions: `USER_LOGIN`, `USER_REGISTER`, `GRAPH_CREATED`, `GRAPH_DELETED`, `ALGORITHM_SUBMITTED`, `ALGORITHM_APPROVED`, `ALGORITHM_REJECTED`, `USER_STATUS_CHANGED`, `USER_ROLE_CHANGED`, `ROLE_UPGRADE_REQUESTED`, `ROLE_UPGRADE_APPROVED`, `ROLE_UPGRADE_REJECTED`

#### [NEW] RoleUpgradeRequest.java
`src/main/java/com/graphapp/model/RoleUpgradeRequest.java`
```
RoleUpgradeRequest: id, userId, requestedRole, status (PENDING/APPROVED/REJECTED), reason, reviewedBy, createdAt, reviewedAt
```

#### [MODIFY] [Graph.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/model/Graph.java)
- Add `userId` (Long) — owner of the graph
- Add `modelType` (String) — generation model used (RANDOM, COMPLETE, GRID, TREE, BARABASI_ALBERT, WATTS_STROGATZ, BIPARTITE)
- Add `layoutStyle` (String) — Cytoscape layout used

#### [MODIFY] [AlgorithmDefinition.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/model/AlgorithmDefinition.java)
- Add `source` field (enum: `BUILTIN`, `CONTRIBUTED`)
- Add `builtinServiceName` (String, nullable — e.g. "dijkstra", "kruskal")
- Add `language` (enum: `JAVA`, `CPP`, `PYTHON`, nullable — only for CONTRIBUTED)
- Add `testCases` (JSON — list of `{input, expectedOutput}`)
- Add `sourceCode` (TEXT — the actual code, for CONTRIBUTED algorithms)

---

### Spring Security + JWT

#### [NEW] spring-boot-starter-security dependency
`pom.xml` — add:
- `spring-boot-starter-security`
- `jjwt-api` / `jjwt-impl` / `jjwt-jackson` (io.jsonwebtoken 0.12.x)

#### [NEW] SecurityConfig.java
`src/main/java/com/graphapp/config/SecurityConfig.java`
- `SecurityFilterChain` bean
- Permit: `/api/auth/**`, `/api/public/**`, Swagger endpoints
- Require `ADMIN` role: `/api/admin/**`
- Require `CONTRIBUTOR` role: `/api/contributor/**`
- Require `USER` role: `/api/user/**`
- JWT filter before `UsernamePasswordAuthenticationFilter`

#### [NEW] JwtService.java
`src/main/java/com/graphapp/service/JwtService.java`
- `generateToken(User)` → JWT with claims: userId, email, role, displayName
- `validateToken(String)` → boolean
- `extractClaims(String)` → Claims
- Token expiry: 24 hours
- Configurable secret via `app.jwt.secret` property

#### [NEW] JwtAuthenticationFilter.java
`src/main/java/com/graphapp/config/JwtAuthenticationFilter.java`
- `OncePerRequestFilter` implementation
- Extract `Authorization: Bearer <token>` header
- Validate token, set `SecurityContextHolder` authentication

#### [NEW] AuthController.java
`src/main/java/com/graphapp/controller/AuthController.java`
- `POST /api/auth/login` — validate credentials, return JWT + user info, log `USER_LOGIN`
- `POST /api/auth/register` — create user (default role=USER), hash password, log `USER_REGISTER`
- `GET /api/auth/me` — return current user info from JWT
- `POST /api/auth/change-password` — update password

#### [NEW] data.sql
`src/main/resources/data.sql`
- Seed default admin account: `admin@graphapp.com` / `Admin@123` (bcrypt)
- Seed built-in algorithm definitions (Dijkstra, Bellman-Ford, A*, Kruskal, Prim, BFS, DFS, PageRank, MaxClique, GraphColoring, Louvain) with `source=BUILTIN`

#### [NEW] ActivityLogRepository.java, ActivityLogService.java
- CRUD for activity logs
- Query methods: `findRecentByLimit`, `countByAction`, `countByActionAndDateRange`

#### [NEW] RoleUpgradeRequestRepository.java
- `findByStatus(PENDING)`, `findByUserId`

---

### API Restructuring

#### [MODIFY] [UserController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/UserController.java)
- Keep at `/api/admin/users` but add `@PreAuthorize("hasRole('ADMIN')")`
- Add `GET /api/admin/users/{id}` — get single user detail
- Add `PATCH /api/admin/users/{id}/access-control` — change role (USER↔CONTRIBUTOR)
- Add `GET /api/admin/role-requests` — list pending upgrade requests
- Add `POST /api/admin/role-requests/{id}/approve`
- Add `POST /api/admin/role-requests/{id}/reject`

#### [MODIFY] [AdminDashboardController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/AdminDashboardController.java)
- Add `@PreAuthorize("hasRole('ADMIN')")`
- `GET /api/admin/stats` — totalUsers, totalLogins, totalAlgorithms, recentLogs
- `GET /api/admin/stats/algorithm-submissions` — daily algorithm submissions chart data

#### [MODIFY] [GraphController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/GraphController.java)
- Move to `/api/user/graphs`
- Add `@PreAuthorize("hasRole('USER')")`
- All graph operations scoped to current user (from JWT)
- `GET /api/user/graphs` — list current user's graphs only
- `POST /api/user/graphs/generate` — generate graph for current user
- `GET /api/user/graphs/{id}` — get graph (verify ownership)
- `DELETE /api/user/graphs/{id}` — delete graph (verify ownership)

#### [MODIFY] [AlgorithmController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/AlgorithmController.java)
- Refactor to **unified execution endpoint**: `POST /api/user/algorithms/execute`
  - Request body: `{ algorithmId, graphId, parameters: { startVertex, endVertex, ... } }`
  - Backend dispatches: BUILTIN → JGraphT service, CONTRIBUTED → Docker sandbox
  - Response includes `steps[]` array for BUILTIN, only `result` for CONTRIBUTED
- `GET /api/user/algorithms` — list APPROVED algorithms, filterable by `graphType` and `category`
- Keep existing JGraphT services as-is internally

#### [MODIFY] [ContributionController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/ContributionController.java)
- Move to `/api/contributor/algorithms`
- Add `@PreAuthorize("hasRole('CONTRIBUTOR')")`
- `GET /api/contributor/algorithms` — list my submissions (all statuses)
- `POST /api/contributor/algorithms` — submit new algorithm (with code, test cases, language)
- `PUT /api/contributor/algorithms/{id}` — update draft/rejected algorithm
- `DELETE /api/contributor/algorithms/{id}` — delete own algorithm
- `POST /api/contributor/algorithms/{id}/run-tests` — execute code in Docker sandbox with test cases

#### [MODIFY] [ExportController.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/controller/ExportController.java)
- Move to `/api/user/graphs/{id}/export`
- Add `@PreAuthorize("hasRole('USER')")`
- `GET /api/user/graphs/{id}/export?format=json|csv`

#### [NEW] PublicController.java
`src/main/java/com/graphapp/controller/PublicController.java`
- `GET /api/public/stats` — total algorithms, total graphs created (for public landing page)

#### [NEW] UserProfileController.java
`src/main/java/com/graphapp/controller/UserProfileController.java`
- `POST /api/user/request-upgrade` — User requests to become Contributor

---

## Phase 2: Docker Sandbox Code Execution (Backend)

### Docker Infrastructure

#### [NEW] CodeExecutionService.java
`src/main/java/com/graphapp/service/CodeExecutionService.java`
- Accept: `language`, `sourceCode`, `stdinInput` (JSON string)
- Create temp directory with source file + input
- `docker run --rm --network=none --memory=256m --cpus=0.5 --timeout=30s` with appropriate image:
  - JAVA → `openjdk:17-slim` (compile + run)
  - PYTHON → `python:3.11-slim`
  - CPP → `gcc:13-slim` (compile + run)
- Read stdout (last JSON line = result), stderr (log output)
- Return: `{ stdout, stderr, exitCode, timedOut }`
- Cleanup temp directory

#### [NEW] TestCaseRunner.java
`src/main/java/com/graphapp/service/TestCaseRunner.java`
- Run code against multiple test cases sequentially
- For each test case: call `CodeExecutionService`, parse output JSON, deep-compare with expected
- Return: `{ results: [{ testCaseIndex, passed, actualOutput, expectedOutput, log }], allPassed }`

#### [NEW] AlgorithmExecutionDispatcher.java
`src/main/java/com/graphapp/service/AlgorithmExecutionDispatcher.java`
- Unified entry point for running any algorithm on a graph
- If `source == BUILTIN`: dispatch to appropriate JGraphT service, build step-by-step response
- If `source == CONTRIBUTED`: serialize graph to JSON, call `CodeExecutionService`, parse result

#### [MODIFY] Existing algorithm services
Add `steps` generation to each built-in algorithm:
- [ShortestPathService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/ShortestPathService.java) — add step tracking for Dijkstra, Bellman-Ford, A*
- [MSTService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/MSTService.java) — add step tracking for Kruskal, Prim
- [PageRankService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/PageRankService.java) — add iteration steps
- [GraphColoringService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/GraphColoringService.java) — add coloring steps
- [LouvainCommunityService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/LouvainCommunityService.java) — add community assignment steps
- [MaxCliqueService.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/service/algorithm/MaxCliqueService.java) — add search steps

#### [MODIFY] [AlgorithmResult.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/dto/AlgorithmResult.java)
- Add `List<AlgorithmStep> steps` field
- Add `String complexity` field

#### [NEW] AlgorithmStep.java
`src/main/java/com/graphapp/dto/AlgorithmStep.java`
```java
@Data @Builder
public class AlgorithmStep {
    private String type; // VISIT_NODE, EXPLORE_EDGE, UPDATE_DISTANCE, PATH_FOUND, etc.
    private String nodeId;
    private String fromNodeId;
    private String toNodeId;
    private Double weight;
    private Map<String, Object> data;
    private String description;
}
```

#### [MODIFY] [docker-compose.yml](file:///d:/graphappbackup/graphapp/docker-compose.yml)
- Mount Docker socket: `/var/run/docker.sock:/var/run/docker.sock` on backend
- Pre-pull sandbox images in an init container or startup script

---

### Graph Generation Models

#### [MODIFY] [GraphGenerator.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/util/GraphGenerator.java)
- Add `modelType` parameter handling
- Implement generation strategies:
  - `RANDOM` (existing Erdős–Rényi, keep current logic)
  - `COMPLETE` — K_n graph
  - `GRID` — rows × cols lattice
  - `TREE` — random spanning tree
  - `BARABASI_ALBERT` — preferential attachment (placeholder, user adds code later)
  - `WATTS_STROGATZ` — small-world rewiring (placeholder)
  - `BIPARTITE` — two-partition random edges (placeholder)

#### [MODIFY] [GraphGenerationRequest.java](file:///d:/graphappbackup/graphapp/src/main/java/com/graphapp/dto/GraphGenerationRequest.java)
- Add `modelType` (String)
- Add `layoutStyle` (String)
- Remove `name` requirement (auto-generate name: "Graph-{timestamp}")

---

## Phase 3: Frontend — Core Infrastructure & Auth Pages

### Dependencies to add (`frontend/package.json`)

```
+ @monaco-editor/react (code editor)
+ jwt-decode (JWT parsing)
- react-simple-code-editor (replaced by Monaco)
- prismjs (replaced by Monaco)
- d3 (replaced by Cytoscape for all visualization)
```

---

### Auth & Routing

#### [MODIFY] [App.jsx](file:///d:/graphappbackup/graphapp/frontend/src/App.jsx) — Complete rewrite
```
Routes:
  / → PublicLanding (if not logged in) OR redirect to role dashboard
  /login → Login
  /register → Register

  /admin/* → AdminLayout (requires ADMIN role)
    /admin/dashboard → AdminDashboard
    /admin/users → UserManagement
    /admin/users/:id → UserDetail
    /admin/approvals → AlgorithmApproval
    /admin/approvals/:id → AlgorithmReviewDetail

  /user/* → UserLayout (requires USER role)
    /user/graphs → GraphList (landing)
    /user/graphs/new → GraphBuilder
    /user/graphs/:id → GraphViewer (Cytoscape + algorithm runner)
    /user/history → GraphHistory

  /contributor/* → ContributorLayout (requires CONTRIBUTOR role)
    /contributor/algorithms → AlgorithmList (landing)
    /contributor/algorithms/new → AlgorithmEditor
    /contributor/algorithms/:id/edit → AlgorithmEditor (edit mode)
```

#### [NEW] ProtectedRoute.jsx
`frontend/src/components/ProtectedRoute.jsx`
- Check `authStore.token` and `authStore.user.role`
- Redirect to `/login` if not authenticated
- Redirect to `/` with 403 toast if wrong role

#### [NEW] Header.jsx
`frontend/src/components/Header.jsx`
- Logo + navigation links (role-specific)
- Right side: if logged in → avatar circle (first letter of name) + dropdown (profile info, logout)
- If not logged in → "Login" button → navigate to `/login`
- Status indicator (green dot = active)

#### [MODIFY] [authStore.js](file:///d:/graphappbackup/graphapp/frontend/src/store/authStore.js)
- Keep Zustand structure
- Update to call real backend `/api/auth/login` and `/api/auth/register`
- Remove mock login
- Add `register` action
- Parse JWT to extract user info

#### [MODIFY] [authService.js](file:///d:/graphappbackup/graphapp/frontend/src/services/authService.js)
- Remove `USE_MOCK` and all mock code
- Implement real API calls: `login`, `register`, `getMe`, `changePassword`

#### [NEW] api.js interceptor update
`frontend/src/services/api.js`
- Axios interceptor: attach `Authorization: Bearer <token>` to all requests
- 401 response interceptor: clear auth, redirect to login

#### [MODIFY] [Login.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Login.jsx) — Redesign
- Clean professional design (Inter font, white card on light gray bg)
- Email + password fields
- "Remember me" checkbox
- Login button
- Links: "Register" and "Forgot Password"
- On success → redirect to role-specific dashboard

#### [MODIFY] [Register.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Register.jsx) — Full implementation
- Display Name, Email, Password, Confirm Password
- On success → auto login → redirect to `/user/graphs`

---

## Phase 4: Frontend — Role-Specific Pages

### Admin Pages

#### [MODIFY] [AdminLayout.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AdminLayout.jsx)
- Sidebar navigation: Dashboard, User Management, Algorithm Approval
- Header with avatar dropdown
- Content area with `<Outlet />`

#### [MODIFY] [Dashboard.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/Dashboard.jsx) — Admin Landing Page
- Stats cards: Total Users, Total Logins (visits), Total Algorithms, Pending Approvals
- Recent Activity Log (timeline list from `activity_logs`)
- Chart: Algorithm submissions per day (using `recharts` — already installed)

#### [MODIFY] [UserManagement.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/UserManagement.jsx)
- Table: Username, Email, Role, Status (Active/Deactive), Action buttons (Activate/Deactivate)
- Search/filter by role and status
- Click row → navigate to `/admin/users/:id`
- Section for pending Role Upgrade Requests (approve/reject)

#### [NEW] UserDetail.jsx
`frontend/src/pages/Admin/UserDetail.jsx`
- Display: Name, Email, Account Name, Access Control (USER/CONTRIBUTOR dropdown), Status
- Active Overview: last login, graphs created, algorithms submitted
- Save button to update role/status

#### [MODIFY] [AlgorithmApproval.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Admin/AlgorithmApproval.jsx)
- Table: Algorithm Name, Submitter, Complexity, Submitted Date, Graph Type, Actions (Approve/Reject)
- Filter by status (PENDING/APPROVED/REJECTED)
- Click row → navigate to `/admin/approvals/:id`

#### [NEW] AlgorithmReviewDetail.jsx
`frontend/src/pages/Admin/AlgorithmReviewDetail.jsx`
- Full details: name, description, category, complexity, graph types, submitted by, date
- Monaco Editor (read-only) showing source code with language dropdown
- Test cases display with run button (calls Docker sandbox)
- Log output panel
- Approve / Reject buttons with feedback textarea

---

### User Pages

#### [NEW] UserLayout.jsx
`frontend/src/pages/User/UserLayout.jsx`
- Top navbar: My Graphs, Create New, History
- Header with avatar dropdown
- Content area

#### [MODIFY] [GraphList.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/GraphList.jsx) → move to `User/GraphList.jsx`
- User's landing page after login
- Grid/list of user's saved graphs (card view: name, type, vertex/edge count, date, thumbnail)
- "Create New Graph" button → navigate to `/user/graphs/new`
- Delete button on each card
- Export buttons (JSON, CSV, PNG, SVG) on each card

#### [MODIFY] [GraphBuilder.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/GraphBuilder.jsx) → move to `User/GraphBuilder.jsx`
- Form fields: Graph Type (directed/undirected), Vertex Count, Edge Count, Min Weight, Max Weight, Model Type (dropdown: 7 options), Layout Style (dropdown: 6 options)
- "Generate" button → POST to backend → redirect to `/user/graphs/:id`

#### [MODIFY] [MyGraph.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/MyGraph.jsx) → refactor into `User/GraphViewer.jsx`
- **Left panel**: Algorithm selector (dropdown filtered by graph type), Start/End vertex selectors, Run button
- **Center**: Cytoscape.js canvas (2D graph, drag-drop nodes, zoom, pan)
- **Right/Bottom panel**: Results — path, total weight, execution time, complexity
- **Playback bar**: Play/Pause/Step-Forward/Step-Back/Speed slider — controls step-by-step animation on Cytoscape
- **Export toolbar**: JSON, CSV, PNG, SVG buttons
- Algorithm dropdown grouped by category, filtered by `supportedGraphTypes` matching current graph type

#### [NEW] GraphHistory.jsx
`frontend/src/pages/User/GraphHistory.jsx`
- Chronological list of all created graphs
- Click to open → navigate to `/user/graphs/:id`
- Date, type, model, vertex/edge count columns

---

### Contributor Pages

#### [NEW] ContributorLayout.jsx
`frontend/src/pages/Contributor/ContributorLayout.jsx`
- Navbar: My Algorithms, Submit New
- Header with avatar dropdown + "Request: Pending/Approved" badge if they requested upgrade

#### [MODIFY] [ContributorDashboard.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/Contributor/Dashboard.jsx) → refactor to `AlgorithmList.jsx`
- Table: Algorithm Name, Category, Status (APPROVED ✓ / PENDING ⏳ / REJECTED ✗ / DRAFT), Date
- Filter tabs: All, Approved, Pending, Rejected, Draft
- Actions: Edit (→ AlgorithmEditor), Delete
- "Submit New Algorithm" button → navigate to `/contributor/algorithms/new`

#### [NEW] AlgorithmEditor.jsx
`frontend/src/pages/Contributor/AlgorithmEditor.jsx`
- **Form section**:
  - Algorithm Name (text input)
  - Description (textarea)
  - Category (dropdown: 9 categories)
  - Graph Types supported (multi-select: DIRECTED, UNDIRECTED)
  - Time Complexity (text input, e.g. "O(V²)")
  - Space Complexity (text input)
- **Code section**:
  - Language dropdown (Java, C++, Python)
  - Monaco Editor with syntax highlighting for selected language
- **Test Cases section**:
  - Input textarea (JSON) + Expected Output textarea (JSON)
  - "Add Test Case" button
  - List of test cases with remove button
- **Run & Test section**:
  - "Run Tests" button → calls `/api/contributor/algorithms/{id}/run-tests`
  - Log output panel (stdout/stderr)
  - Test results: ✓ / ✗ per test case
- **Submit section**:
  - "Send to Admin" button — **disabled** until all test cases pass
  - In edit mode: pre-fill all fields from existing algorithm data

---

### Public Pages

#### [MODIFY] [HomePage.jsx](file:///d:/graphappbackup/graphapp/frontend/src/pages/HomePage.jsx) → Public Landing
- Hero section: system name, description, illustration
- Stats: "X algorithms available", "Y graphs created"
- CTA buttons: Login / Register
- If already logged in → redirect to role dashboard

---

## Phase 5: Polish, Integration & Docker

### Cytoscape.js Enhancements

#### [MODIFY] [GraphCanvas.jsx](file:///d:/graphappbackup/graphapp/frontend/src/components/GraphCanvas.jsx)
- Full Cytoscape.js integration (replace any D3 remnants)
- Support all 6 layout styles
- Node styling: circle with label, configurable colors
- Edge styling: arrows for directed, labels for weights
- Drag-and-drop nodes
- Zoom/pan controls
- **Highlight system**: method to highlight nodes/edges by ID (for algorithm results)
- **Step animation**: accept `steps[]` array, animate highlighting per step with configurable speed

#### [MODIFY] [PlaybackControlPanel.jsx](file:///d:/graphappbackup/graphapp/frontend/src/components/PlaybackControlPanel.jsx)
- Play / Pause / Step Forward / Step Back / Reset buttons
- Speed slider (0.5x — 4x)
- Step counter (Step 3 of 15)
- Progress bar
- Current step description text

#### [NEW] ExportToolbar.jsx
`frontend/src/components/ExportToolbar.jsx`
- Buttons: Export JSON, Export CSV, Export PNG, Export SVG
- JSON/CSV: call backend API, trigger download
- PNG/SVG: call `cy.png()` / `cy.svg()`, create blob, trigger download

---

### Docker Configuration

#### [MODIFY] [docker-compose.yml](file:///d:/graphappbackup/graphapp/docker-compose.yml)
- Add Docker socket mount to backend service
- Add code-sandbox network (isolated)
- Add init service to pre-pull sandbox images

#### [MODIFY] [Dockerfile](file:///d:/graphappbackup/graphapp/Dockerfile)
- Install Docker CLI in backend image (for spawning sandbox containers)

#### [NEW] docker/sandbox/Dockerfile.java, Dockerfile.python, Dockerfile.cpp
- Minimal sandbox images with:
  - No network access
  - Resource limits
  - Timeout enforcement
  - Stdin/stdout JSON protocol

---

### Application Properties

#### [MODIFY] [application.properties](file:///d:/graphappbackup/graphapp/src/main/resources/application.properties)
- Add JWT config: `app.jwt.secret`, `app.jwt.expiration-ms`
- Add sandbox config: `app.sandbox.timeout-seconds=30`, `app.sandbox.memory-limit=256m`
- Add `spring.jpa.defer-datasource-initialization=true` (for data.sql to run after schema creation)

---

## Implementation Order

| Order | Phase | What | Testable via |
|-------|-------|------|-------------|
| 1 | Phase 1 | Auth + JWT + DB schema changes + API restructuring | Postman / Swagger |
| 2 | Phase 3 | Frontend auth (Login, Register, routing, protected routes) | Browser — login flow |
| 3 | Phase 4a | Admin pages (Dashboard, UserMgmt, AlgorithmApproval) | Browser — admin login |
| 4 | Phase 4b | User pages (GraphList, GraphBuilder, GraphViewer) | Browser — user login |
| 5 | Phase 4c | Contributor pages (AlgorithmList, AlgorithmEditor) | Browser — contributor login |
| 6 | Phase 2 | Docker sandbox + code execution + test case runner | Contributor submits code |
| 7 | Phase 5 | Cytoscape polish, playback, export, Docker compose | Full integration test |

---

## Verification Plan

### Automated Tests
```bash
# Backend build + existing tests
mvn clean install

# Backend-only run
mvn spring-boot:run

# Frontend lint
cd frontend && npm run lint

# Frontend build
cd frontend && npm run build
```

### Manual Verification
1. **Auth flow**: Register → Login → JWT stored → protected routes enforce role
2. **Admin flow**: Login as admin → see dashboard stats → manage users → approve/reject algorithms
3. **User flow**: Login as user → create graph (all 7 models) → run algorithms → see playback → export
4. **Contributor flow**: Login as contributor → write code in Monaco → run test cases → submit to admin
5. **Docker sandbox**: Contributor code executes in isolated container, returns results
6. **Role upgrade**: User requests contributor → Admin sees request → approves → User becomes Contributor
7. **Graph visualization**: Cytoscape renders graph, playback animates steps, drag-drop works, export PNG/SVG
