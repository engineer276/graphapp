# Plan: graph-layout-overlap-fix

- slug: graph-layout-overlap-fix
- intent: clear
- review_required: false
- status: plan-written
- created: 2026-08-19
- draft: `.omo/drafts/graph-layout-overlap-fix.md`

## Context

**Thư viện thực tế (đã xác định):** Cytoscape.js qua `react-cytoscapejs` (`frontend/src/components/GraphCanvas.jsx:2-4`). D3 (`d3`) chỉ vẽ SVG glow overlay — KHÔNG phải engine layout. → Giữ Cytoscape, không đổi thư viện.

**Nguyên nhân chồng (đã đọc source):**
- `buildLayout` (`GraphCanvas.jsx:37-54`): `cose` mặc định `nodeRepulsion: 8000` (thấp), `idealEdgeLength: 120` (ngắn) → 20-30 đỉnh sat nhau, "co cụm". `circle` không có `spacingFactor` → đỉnh sat trên vòng. Không có `randomize`/`spacingFactor` cho `cose`.
- Không có effect re-run layout khi `graph` prop đổi → đổi đồ thị mà layout không chạy lại → "co cụm" ở góc.
- Edge stylesheet (`:182-200`): `curve-style: 'bezier'` nhưng không set `control-point-step-size` (Cytoscape default 40px) → parallel edge sát.

**Fact (Cytoscape.js docs, context7 `/cytoscape/cytoscape.js`, source High reputation):**
> "Bezier edges are bundled and drawn as quadratic bezier curves, with curvature varied to separate parallel edges. The center edge in an odd-numbered bundle is a straight line. `control-point-step-size` = spacing between parallel edges."

→ Giữ `bezier` (auto-distribute parallel edges), tăng `control-point-step-size`. Fallback `unbundled-bezier` (manual control points) nếu QA vẫn chồng — chỉ dùng khi cần.

**Tính năng phải giữ (đã đọc source):**
- Tooltip: `onNodeOver`/`onEdgeOver` (`:577-609`).
- D3 overlay glow: `drawRef` (`:406-557`).
- `applyHighlights` (`:223-401`) — highlight/path/playback.
- Drag/zoom controls (`:624-633`), `fitGraph()` imperative (`:638-643`).
- Playback qua `steps`/`currentStep` props từ `GraphViewer.jsx`.

**Không có utils layout dùng chung riêng** — `buildLayout`/`getDefaultLayout` nằm trong `GraphCanvas.jsx` và đã export (`:732`). Constraint "tái sử dụng và mở rộng" → mở rộng chính 2 hàm này.

## Scope

- **IN:** `frontend/src/components/GraphCanvas.jsx` — `buildLayout` (`:37-54`), edge stylesheet (`:182-200`), thêm `useEffect` re-layout sau `useImperativeHandle` (~`:643`).
- **OUT (verify-only):** `frontend/src/pages/User/GraphViewer.jsx` — không sửa, chỉ xác nhận playback/nodeColors không bị phá.
- **MUST-NOT-HAVE:** không thêm thư viện visualization mới (không `fcose`, không `klay`); không đổi format dữ liệu graph (`vertices`/`edges`/`steps`); không refactor `applyHighlights`/tooltip/overlay; không đổi backend/data model/algorithm service; không thêm tính năng ngoài layout/rendering.

## Approach (trình bày trước khi áp — đúng process user yêu cầu)

1. Tune `buildLayout` cho 6 layout: tăng spacing/repulsion/edgeSep, thêm `spacingFactor`/`randomize`/`animate:false`/`fit:true` nhất quán.
2. Tăng `control-point-step-size` trên edge stylesheet → parallel edge tách rõ.
3. Thêm `useEffect` re-run layout + auto-fit khi `graph` prop đổi.
4. QA: render fixture 25 đỉnh dày + 3 parallel edge, assert không chồng node-box + parallel edge midpoint distinct.

---

## Todos

- [x] 1. Tune `buildLayout` params cho cả 6 layout
  - **File:** `frontend/src/components/GraphCanvas.jsx:37-54` (hàm `buildLayout`).
  - **Thay đổi:** thay toàn bộ body `buildLayout` bằng phiên bản sau (giữ export hiện có — `buildLayout` đã export ở `:732`):
    ```js
    const buildLayout = (name) => {
      const base = { padding: 50, animate: false, fit: true };
      switch (name) {
        case 'breadthfirst':
          return { ...base, name: 'breadthfirst', directed: true, spacingFactor: 1.5 };
        case 'circle':
          return { ...base, name: 'circle', spacingFactor: 1.3 };
        case 'concentric':
          return { ...base, name: 'concentric', minNodeSpacing: 60, spacingFactor: 1.5 };
        case 'grid':
          return { ...base, name: 'grid', avoidOverlap: true, spacingFactor: 1.2 };
        case 'dagre':
          return { ...base, name: 'dagre', rankDir: 'TB', spacingFactor: 1.2, nodeSep: 70, edgeSep: 30, rankSep: 90 };
        case 'cose':
        default:
          return {
            ...base,
            name: 'cose',
            nodeRepulsion: 40000,
            idealEdgeLength: 200,
            nodeSeparation: 60,
            edgeSeparation: 40,
            spacingFactor: 1.5,
            randomize: true,
            animate: false,
          };
      }
    };
    ```
  - **Acceptance:** `buildLayout('cose')` trả object có `nodeRepulsion:40000, idealEdgeLength:200, spacingFactor:1.5, randomize:true`; `buildLayout('circle')` có `spacingFactor:1.3`; `buildLayout('grid')` có `avoidOverlap:true`. `base` có `fit:true` để layout auto-fit viewport sau khi chạy.
  - **QA:** chạy `cd frontend && npm run lint` (phải sạch, `--max-warnings 0`); thêm 1 unit check nhanh: tạm throw trong dev console không cần — lint + visual ở todo 4 đủ. Evidence: output lint sạch.
  - **Commit:** `fix(graph): increase layout spacing to prevent node/edge overlap`

- [x] 2. Tăng parallel-edge separation trong edge stylesheet
  - **File:** `frontend/src/components/GraphCanvas.jsx:182-200` (stylesheet entry `selector: 'edge'`).
  - **Thay đổi:** thêm 1 dòng vào object style của edge (giữ nguyên mọi property hiện có — `width`, `line-color`, `opacity`, `curve-style`, `label`, ...):
    ```js
    'control-point-step-size': 60,
    ```
    Đặt sau dòng `'curve-style': 'bezier',` (`:188`). KHÔNG đổi `curve-style` (giữ `bezier` — Cytoscape auto-distribute parallel edges theo docs).
  - **Fallback (chỉ nếu QA todo 4 cho thấy parallel edge vẫn chồng):** đổi `curve-style` thành `'unbundled-bezier'` + thêm `'control-point-distances': 'data(cpDist)'` và tính `data.cpDist` per-edge trong `elements` memo (`:126-130`) dựa trên index của edge trong nhóm parallel cùng (s,t) — offset = `(parallelIndex - (parallelCount-1)/2) * 40`. CHỈ áp fallback khi visual QA fail; nếu không fail, giữ bezier đơn giản.
  - **Acceptance:** edge stylesheet có `control-point-step-size: 60`; `curve-style` vẫn `bezier`; các property khác không đổi.
  - **QA:** `cd frontend && npm run lint` sạch. Visual check ở todo 4.
  - **Commit:** `fix(graph): widen parallel edge spacing via control-point-step-size`

- [x] 3. Thêm effect re-run layout + auto-fit khi `graph` prop đổi
  - **File:** `frontend/src/components/GraphCanvas.jsx` — chèn `useEffect` mới SAU `useImperativeHandle` block (`:638-643`), TRƯỚC `if (!graph) return null;` (`:645`).
  - **Thay đổi:** thêm:
    ```js
    // Re-run layout + auto-fit whenever the graph instance changes (new graph loaded),
    // so nodes never stay clumped in a corner from the previous layout.
    useEffect(() => {
      const cy = cyRef.current;
      if (!cyReady || !cy || !graph) return;
      const lay = cy.layout(cyLayout);
      lay.run();
      lay.one('layoutstop', () => cy.fit(undefined, 50));
    }, [graph, cyReady, cyLayout]);
    ```
  - **Acceptance:** khi `graph` prop đổi (user load đồ thị khác), layout chạy lại + `cy.fit(undefined, 50)` chạy sau `layoutstop`. Effect cleanup không leak (layout chạy đồng bộ, không cần cleanup vì Cytoscape tự quản).
  - **QA:** `cd frontend && npm run lint` sạch. Visual: load đồ thị A → load đồ thị B (đỉnh khác) → verify B không "co cụm" ở góc (screenshot ở todo 4).
  - **Commit:** `fix(graph): re-run layout and auto-fit on graph change`

- [x] 4. QA — render fixture đồ thị dày + multi-edge, assert không chồng
  - **File:** không sửa file; chạy verification.
  - **Fixture:** đồ thị 25 đỉnh, ~60 cạnh, trong đó có 1 cặp đỉnh (A,B) có 3 parallel edge. Dùng đồ thị sample có sẵn trong app (generator hoặc load từ DB) — nếu không có fixture sẵn, dùng backend graph generator sinh 1 đồ thị RANDOM 25 đỉnh + thêm thủ công 2 edge A→B nữa.
  - **Steps:**
    1. `cd frontend && npm run dev` (port 3000, proxy /api → 8080).
    2. Mở `http://localhost:3000`, load/generate fixture graph 25 đỉnh.
    3. Mở DevTools console, chạy:
       ```js
       const cy = window.__cy__ || document.querySelector('canvas')?.__cy__; // hoặc lấy cy ref qua React DevTools
       // assert không chồng node-box:
       const nodes = cy.nodes();
       let overlap = 0;
       for (let i = 0; i < nodes.length; i++) for (let j = i+1; j < nodes.length; j++) {
         const a = nodes[i].boundingBox(), b = nodes[j].boundingBox();
         if (a.x1 < b.x2 && b.x1 < a.x2 && a.y1 < b.y2 && b.y1 < a.y2) overlap++;
       }
       console.log('node overlaps:', overlap); // must be 0
       // assert parallel edge midpoint distinct:
       const edges = cy.edges();
       const grouped = {};
       edges.forEach(e => { const k = [e.source().id(), e.target().id()].sort().join('|'); (grouped[k] ||= []).push(e); });
       let badParallel = 0;
       Object.values(grouped).forEach(arr => { if (arr.length < 2) return; const mids = arr.map(e => JSON.stringify(e.midpoint())); if (new Set(mids).size !== mids.length) badParallel++; });
       console.log('parallel groups with identical midpoints:', badParallel); // must be 0
       ```
       (Nếu `window.__cy__` chưa expose, worker thêm 1 dòng `window.__cy__ = cy` tạm trong `cy={(cy) => {...}}` callback (`:665`) — revert sau QA.)
    4. Screenshot canvas → lưu `frontend/qa-layout-fix.png`.
  - **Acceptance:** `node overlaps: 0` VÀ `parallel groups with identical midpoints: 0`. Screenshot hiển thị 25 đỉnh rải đều, 3 parallel edge A-B tách thành 3 cung rõ ràng.
  - **QA (agent-executed):** chính bước này — chạy dev server + console assertions + screenshot. Evidence: `qa-layout-fix.png` + console log 2 dòng `0`.
  - **Commit:** không commit (QA artifact). Nếu phải expose `window.__cy__` tạm, revert trước kết thúc.

---

## Final verification wave

- [x] F1. Lint sạch
  - **Cmd:** `cd frontend && npm run lint`
  - **Acceptance:** exit 0, `--max-warnings 0`, không warning.
  - **Evidence:** terminal output.

- [x] F2. Tính năng hiện có không bị phá (tooltip / highlight / playback)
  - **Scope:** chạy 1 thuật toán có playback (ví dụ BFS/DFS traversal hoặc Dijkstra), verify: (a) hover node/edge hiện tooltip, (b) step-by-step highlight chạy, (c) D3 glow overlay vẫn vẽ, (d) drag/zoom buttons hoạt động.
  - **Cmd:** `cd frontend && npm run dev` → mở app → chạy 1 thuật toán traversal → quan sát.
  - **Acceptance:** tooltip hiện khi hover; highlight đổi màu theo step; glow overlay vẽ; zoom/drag hoạt động.
  - **Evidence:** screenshot playback ở mid-step + 1 dòng xác nhận tooltip hiện.

---

## Dependency matrix

| Task | Phụ thuộc | Lý do |
|------|-----------|-------|
| 1 | — | độc lập (chỉ đổi params) |
| 2 | — | độc lập (chỉ thêm 1 style prop) |
| 3 | 1 | effect dùng `cyLayout` (memo từ `buildLayout`) — cần todo 1 chạy trước để params mới có hiệu lực khi re-layout |
| 4 | 1, 2, 3 | QA verify cả 3 thay đổi cùng lúc |
| F1 | 1, 2, 3 | lint sau khi code xong |
| F2 | 1, 2, 3 | smoke test feature nguyên vẹn |

**Thứ tự thực thi khuyến nghị:** 1 → 2 → 3 → F1 → 4 → F2 (F1 sớm để bắt syntax error; 4 cần dev server nên sau lint; F2 cuối).

## Notes cho worker
- Dùng `edit` tool (không Serena) cho `.jsx` — AGENTS.md/CLAUDE.md: `.java` mới cần Serena, `.jsx` dùng `edit`.
- Mỗi edit `.jsx` có thể trigger hook "COMMENT/DOCSTRING DETECTED" nếu thêm comment — comment ở todo 3 là giải thích effect (cần thiết, giữ 1 dòng ngắn). Nếu hook fire, trả lời "necessary comment — explains why effect exists (regression guard)".
- KHÔNG chạy `git commit` nếu chưa xong F1 (lint) — worker commit từng todo theo message đã ghi, nhưng F1 phải sạch trước.
- Ponytail: KHÔNG thêm extension `fcose`/`klay` — `cose` built-in đã đủ sau khi tune. KHÔNG refactor `applyHighlights`/`drawRef`.
