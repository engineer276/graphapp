# Draft: graph-layout-overlap-fix

- slug: graph-layout-overlap-fix
- intent: clear
- review_required: false
- status: awaiting-approval
- created: 2026-08-19

## Intent verdict
CLEAR. Outcome được specify rõ: sửa logic layout/rendering của Cytoscape.js để hết chồng node/edge, giữ thư viện, giữ data model, giữ tính năng (tooltip/animation/playback). Success criteria rõ (20-30 đỉnh không che, không chồng, multi-edge tách). Không có modifier "high accuracy" → review_required false.

## Forks resolved (best-practice defaults adopted — no questions needed)
1. **Layout algorithm:** giữ `cose` built-in (không thêm extension `fcose` — tránh dependency mới). Tune params: tăng `nodeRepulsion` (8000→40000), tăng `idealEdgeLength` (120→200), thêm `spacingFactor: 1.5`, `randomize: true`, `animate: false`, `nodeSeparation: 60`, `edgeSeparation: 40`. Lý do: cose built-in đã đủ cho 20-30 đỉnh nếu params đủ rộng; thêm extension là over-engineering (ponytail).
2. **Multi-edge tách:** giữ `curve-style: 'bezier'` (Cytoscape auto-spaces parallel edges). Tăng spacing qua `edge-distances` + thêm `control-point-step-size` nếu cần. Nếu auto-space vẫn chồng → fallback `unbundled-bezier` với `control-point-distances` tính theo index của parallel edge. Default adopt: giữ bezier, verify trong QA.
3. **Node spacing:** thêm `minNodeSpacing` cho cose (Cytoscape cose hỗ trợ), tăng node size floor (30→34) để gap tối thiểu. `avoidOverlap: true` cho grid đã có.
4. **Auto-fit / re-layout:** thêm `useEffect` re-run layout khi `graph` prop đổi (bằng `cy.layout(cyLayout).run()`), + `cy.fit(undefined, 50)` sau layoutstop. Giữ `fitGraph()` imperative.
5. **Không đổi:** data model, format graph, thư viện, tooltip/overlay/highlight/playback logic.

## Scope
- IN: `frontend/src/components/GraphCanvas.jsx` (`buildLayout`, `getDefaultLayout`, stylesheet node/edge, thêm effect re-layout).
- IN (verify-only): `frontend/src/pages/User/GraphViewer.jsx` (xem playback/nodeColors không bị phá).
- OUT: backend, data model, thuật toán service, constants (trừ khi kind map cần thêm — không cần).
- MUST-NOT-HAVE: không thêm thư viện visualization mới; không đổi format dữ liệu graph; không refactor highlight/tooltip/overlay; không thêm tính năng ngoài layout/rendering.

## Approach (ngắn gọn — trình bày trước khi áp, đúng process của user)
1. Tune `buildLayout` params cho tất cả 6 layout (cose, breadthfirst, circle, concentric, grid, dagre) — tăng spacing/repulsion/edgeSep, thêm spacingFactor/randomize/avoidOverlap一致的.
2. Thêm `curve-style` fallback cho multi-edge: giữ bezier, tăng `edge-distances`/`control-point-step-size`; nếu QA cho thấy chồng → unbundled-bezier.
3. Thêm `useEffect` re-run layout + auto-fit khi `graph` prop đổi (dùng `cy.layout(cyLayout).run()` then `cy.fit`).
4. QA: render đồ thị mẫu 20-30 đỉnh nhiều cạnh + multi-edge, screenshot verify không chồng/che.

## Approval gate
Approach đã record. Waiting user OK để viết plan đầy đủ dưới `.omo/plans/`.
