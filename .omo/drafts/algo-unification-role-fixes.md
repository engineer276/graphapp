# Draft — algo-unification-role-fixes

- **slug:** algo-unification-role-fixes
- **intent:** clear
- **review_required:** false
- **classification:** Architecture-adjacent Standard (Issue 3+4 chạm contract xuyên suốt built-in/contributor/30 templates/3 ngôn ngữ; nhưng gói gọn trong 1 plan)
- **status:** plan-written (Metis gap analysis complete; 4 BLOCKER + 6 GAP + 3 NIT folded into `.omo/plans/algo-unification-role-fixes.md`; ADR-002 + glossary planned in todo 1)
- **date:** 2026-08-18
- **plan_path:** .omo/plans/algo-unification-role-fixes.md
- **docs:** .omo/docs/adr-002-unified-algorithm-io-contract.md + .omo/docs/glossary-algo.md (planned)

## Request
Sửa 4 lỗi phát sinh sau khi chạy plan `role-upgrade-module-fixes.md`:
1. Không có nút upgrade role / form điền yêu cầu upgrade ở trang User
2. Thuật toán Bellman-Ford và highlight đồ thị hoạt động không đúng ở trang User
3. Thống nhất highlight đồ thị + hiển thị kết quả giữa thuật toán có sẵn (built-in) và thuật toán từ Contributor (đã duyệt)
4. Thống nhất I/O contract + code mẫu template cho Contributor viết theo, tránh lỗi, chạy trơn tru theo từng Category

Tuân thủ CLAUDE.md (surgical changes, simplicity first, think before coding).

## Ground truth (verified against code via codegraph_explore)

### Issue 1 — Không có nút upgrade role ở trang User
- **Root cause (verified):** `UserLayout.jsx:121` điều hướng `navigate('/profile')` nhưng route thực tế là `/user/profile` (App.jsx:39). Rơi vào catch-all `path="*"` → `Navigate to="/"` → user không bao giờ tới ProfilePage.
- `ProfilePage.jsx:153-165` **CÓ** nút "Become Contributor" → `navigate('/user/change-role')`, nhưng chỉ hiện khi `user?.role === 'user'`.
- `ChangeRolePage.jsx` tồn tại, đầy đủ form upload CV + reason + status display (PENDING/APPROVED/REJECTED + resubmit) — kết quả của plan trước.
- `App.jsx:47-54` route `/user/change-role` guard `roles={['user']}` — đúng, chỉ user mới thấy.
- **Kết luận:** Fix duy nhất cần thiết = sửa `navigate('/profile')` → `navigate('/user/profile')` trong UserLayout. Nhưng user nói "không có nút upgrade role ở trang User" → có thể muốn nút trực tiếp trong nav, không phải giấu trong Profile.

### Issue 2 — Bellman-Ford hoạt động không đúng
- **Root cause (verified):** `ShortestPathService.java:194-227` — vòng lặp relax chỉ kiểm tra `dist.get(u) + w < dist.get(v)` theo chiều `source→target` của edge. Với đồ thị **vô hướng**, JGraphT lưu mỗi edge một lần với `getEdgeSource`/`getEdgeTarget` orientation tùy ý → mất một nửa phép relax → kết quả sai.
- `converter.toJGraphT(graph)` tạo graph theo `graph.getType()` (DIRECTED/UNDIRECTED). Với UNDIRECTED, cần relax cả hai chiều: `dist(u)+w < dist(v)` VÀ `dist(v)+w < dist(u)`.
- `dijkstra` (line 100-113) dùng `jgraph.outgoingEdgesOf(v)` → JGraphT tự xử lý vô hướng → **dijkstra đúng**. `bellmanFord` dùng `jgraph.edgeSet()` + manual source/target → **bug**.
- Frontend highlight cho Bellman-Ford: GraphViewer.jsx:206-238 case 'path' — accumulate visited nodes/edges từ steps + show full path ở step cuối. Steps từ built-in Bellman-Ford có type START/ITERATION/VISIT. ITERATION steps bị filter out ở line 124 (`s.type !== 'ITERATION'`) → traversalOrder mất. Nhưng highlight vẫn dùng steps trực tiếp (line 208-233) nên ITERATION không ảnh hưởng highlight. **Frontend highlight OK** — bug là backend trả path sai.

### Issue 3 — Built-in vs Contributor highlight khác nhau
- **Root cause (verified):** `AlgorithmExecutionDispatcher.java:215-224` — `executeContributed` set `.result(exec.getStdout())` (raw string). Frontend `GraphViewer.jsx` kỳ vọng `algorithmResult.result` là JSON object/array:
  - `subgraph` (line 243-246): `algorithmResult.result.mstEdges` / `.edges` / `.cliqueEdges` → string không có → crash/empty
  - `coloring` (line 338): `Array.isArray(algorithmResult.result)` → string không phải array → undefined
  - `heatmap` (line 308): `Array.isArray(algorithmResult.result)` → string → undefined
  - `cluster` (line 341): `algorithmResult.result[0]?.cluster` → string index → undefined
- Built-in trả `result` là structured object (e.g. MSTService trả Map với `mstEdges`, PageRankService trả List<{vertex, score, rank}>). Contributor trả raw string → **frontend không render được highlight cho contributor**.
- `executeContributed` cũng không set `totalWeight`, `statistics`, `executionTimeMs` → contributor result nghèo nàn.
- Steps cho contributor: chỉ `buildStepsFromPath` (START/VISIT/END) hoặc `buildStepsFromEdgeList` (ADD_EDGE) — không có weight, frontier, ITERATION, ASSIGN_COLOR, ASSIGN_COMMUNITY. Built-in có đầy đủ step types.
- `visualizationType` **có** được set cho contributor (line 223: `.visualizationType(definition.getVisualizationType())`) → frontend biết kind. Nhưng data không khớp kind.

### Issue 4 — I/O contract không nhất quán
- **Input (verified):** `serializeGraph` (dispatcher:295-329) gửi JSON:
  ```json
  {"vertices": ["A","B","C"], "edges": [{"from":"A","to":"B","weight":1.5}], "source":"A", "target":"C"}
  ```
  Vertices = **string array**. Nhưng `cp_solver.py` (template, line 25) kỳ vọng `v['id']` (vertex = **object có field id**). `graph_coloring_cp.py` (line 23) cũng `v['id']`. **Mismatch** — CSP templates crash với input thực tế.
  `shortest_path.py` (line 9) dùng `d.get("vertices", [])` rồi `verts[0]` — hoạt động với string array. Nhưng `e["from"]`/`e["to"]` (line 16) khớp với serializeGraph. **OK cho shortest path, broken cho CSP.**
- **Output:** Không có unified schema. Mỗi template xuất JSON khác nhau:
  - `shortest_path.py`: `{distances, path, source, target, totalWeight}`
  - `cp_solver.py`: `{solved, assignment, steps, variableCount, constraintCount}`
  - `graph_coloring_cp.py`: `{solved, assignment, chromatic_number, steps, variableCount, constraintCount}`
  - Dispatcher chỉ extract `path` và `edges`/`mst` → bỏ sót `distances`, `totalWeight`, `assignment`, `steps` (contributor steps), `chromatic_number`.
- **30 template files** across Python/Java/C++ × 11 categories (shortest_path, mst, traversal_bfs, clique, centrality, community, clustering, graph_coloring, cp_solver, constrained_clustering, other). Không có file docs/README nào giải thích I/O contract.
- **Category system:** `AlgorithmDefinition.category` (String field, line 49). `BuiltinAlgorithmRegistry` định nghĩa categories. `VISUALIZATION_TYPES` (frontend) map 6 loại → 6 display kinds.

## Components ledger
- **C1 role-upgrade-entry** — sửa/ thêm nút upgrade role ở trang User để user tới ChangeRolePage. (ev: UserLayout.jsx:121, ProfilePage.jsx:153, App.jsx:47)
- **C2 bellman-ford-fix** — sửa thuật toán Bellman-Ford relax cả 2 chiều cho đồ thị vô hướng. (ev: ShortestPathService.java:194-227)
- **C3 contributor-result-unification** — parse contributor stdout JSON thành structured `result` object; set `totalWeight`/`statistics`; thống nhất highlight. (ev: AlgorithmExecutionDispatcher.java:150-225, GraphViewer.jsx:202-300)
- **C4 io-contract-template-standardization** — định nghĩa unified I/O schema; sửa templates; viết docs/ADR. (ev: serializeGraph:295, 30 template files, frontend/src/data/templates/)

## Adopted defaults (not questioned — recorded)
- Bellman-Ford fix = check `graph.getType()`, relax both directions for UNDIRECTED, single direction for DIRECTED. Technical correctness, not a fork.
- Dispatcher must parse contributor stdout as JSON and set structured `result` (not raw string). This is a bug fix, not a fork.
- `visualizationType` already set for contributor — keep, no change.
- ADR + glossary to be written per grill-with-docs skill.
- Test strategy = tests-after (JUnit + Mockito for backend; `npm run lint` + manual QA for frontend). Matches repo conventions (no frontend test framework).

## Fork decisions (user-answered 2026-08-18)
- **F1 = Thêm nav item + sửa bug:** sửa `navigate('/profile')`→`'/user/profile'` trong UserLayout.jsx:121 VÀ thêm nav item "Become Contributor" (icon ArrowUpCircle) cho `role='user'` trong `navFor()`.
- **F2 = Hybrid schema:** Required: `{success, path?|edges?, totalWeight?}`. Optional: `{steps?, statistics?, distances?}`. Dispatcher dùng `steps` nếu có, synthesizes từ `path`/`edges` nếu không.
- **F3 = Object với id required:** `serializeGraph` gửi `vertices: [{id, label}]` thay vì `["A","B"]`. `source`/`target` stay strings (vertex IDs).
- **F4 = Python only (11 files):** Rewrite 11 Python templates làm canonical reference. Java/C++ (18 files) noted as gap — không rewrite trong plan này.
- **F5 = tests-after** (adopted default, confirmed): JUnit+Mockito cho backend, `npm run lint` + manual QA cho frontend.

## Known risks (recorded, not blocking)
- **R1 Java/C++ template breakage:** thay đổi serializeGraph sang object vertices → Java/C++ templates dùng `verts[0]` as string sẽ crash. F4 chỉ rewrite Python. Java/C++ gap noted trong ADR. Nếu có existing approved Java/C++ contributor algorithms, chúng sẽ break — cần migration (out of scope, noted as risk).
- **R2 existing approved contributor algorithms:** nếu DB có algorithms đã approved dùng old input format (string vertices), chúng sẽ break sau khi serializeGraph đổi. Cần audit + migration note.
- **R3 ProtectedRoute hierarchy:** plan trước đã làm hierarchy admin≥contributor≥user. Nav item "Become Contributor" cho role='user' cần đảm bảo contributor/admin không thấy (đã có → không cần upgrade).

## Next workflow action
Plan written + Metis folded. `review_required: false` (CLEAR intent, user did not request high accuracy). Present the plan summary, then ask ONE question: start work now, or run the dual high-accuracy review first? Never pick for the user; never begin execution.
