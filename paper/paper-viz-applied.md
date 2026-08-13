# Áp dụng từ paper: Constraint Graph Visualization vào Graph Algorithm Platform

---

## 1. Giới thiệu

Paper **"Constraint Graph Visualization"** (Anthony Mak, University of Glasgow, 2017) đề xuất mã hoá cấu trúc đồ thị ràng buộc (constraint graph) và các chỉ số thuật toán vào thuộc tính hình ảnh: kích thước node, độ dày cạnh, màu sắc, và animation. Các nguyên tắc cốt lõi: "good mappings reveal information", "use multiple metaphors of the same data", và "don't swarm the user with too much graphical information" (§5, §6).

Phần này ghi lại những gì đã được áp dụng vào codebase Graph Algorithm Platform (repo này), phân biệt rõ "đã code", "đã có sẵn từ trước", và "chưa làm".

---

## 2. Bảng mapping đã ứng dụng

| Paper concept | Nguồn trong paper | Implementation trong GraphCanvas.jsx |
|---|---|---|
| Node size encode "domain size" hoặc "change frequency" | §6.1.2, §8: "larger node represents a variable with larger domain size"; §8: "larger node sizes represent more backtracking" | `width`/`height` = `mapData('degree', minDeg, maxDeg, 30, 60)` — degree (mức độ kết nối) làm proxy cho mức độ ràng buộc của node. Khi `min === max`, fallback static 36px. |
| Edge thickness encode "how constrained two variables are" | §6.1.2: "the more constraints there are between two variables, the thicker is the edge" | `width` = `mapData('weight', 1, maxWeight, 1, 8)` — trọng số cạnh → độ dày từ 1px đến 8px. Khi `maxWeight <= 1` (đồ thị vô hướng không trọng số), fallback static 2px. |
| "Good mappings reveal information on demand" | §6: "there need to be good mappings from what one is trying to visualize to how one is going to visualize" | Tooltip luôn hiển thị `Degree: N`. Khi PageRank đang chạy, thêm `Score` và `Rank`. Information xuất hiện trên demand khi hover, không gây overload khi chưa cần. |
| Multiple visual channels cần ổn định | §5: "multiple metaphors of the same data reveal extra information" | **Bug fix:** memoize stylesheet bằng `useMemo([degreeRange, maxWeight])`. Trước fix, mỗi render tạo stylesheet object mới → Cytoscape reapplied → inline styles (PageRank sizing, BFS highlight) bị override. Loại bỏ `width, height` khỏi `transition-property` để mapped values không bị transition conflict. |

---

## 3. Đã có sẵn từ trước (liên quan paper, không phải thay đổi mới)

- **Node colour theo thuật toán / PageRank score**: `nodeColors` và `scoreDomain` đã được sử dụng để tô màu node theo kết quả thuật toán. Tương ứng §6.1.2: "Node Color can be used to represent whatever property or type a variable has."
- **Animation step-by-step**: BFS, DFS, Dijkstra đều chạy từng bước với highlight currentNode/currentEdge. Tương ứng §6.2.2: "the best way to visualize constraint propagation is to use animation."
- **Cytoscape rendering**: Toàn bộ đồ thị render qua `react-cytoscapejs` với layout force-directed (cose). Đã hỗ trợ directed/undirected, weighted/unweighted.

---

## 4. Chưa áp dụng (giới hạn)

Paper là về **constraint programming (CP)**, không phải graph algorithms nói chung. Node = biến, edge = ràng buộc trong CSP. Platform này là BFS/DFS/PageRank/coloring/MST, nên áp dụng theo **nguyên tắc tương tự** (metric → visual channel), không phải literal.

Các ý từ paper chưa được thực hiện:

- **Domain size thật**: Paper dùng node size cho domain size của biến CSP. Platform dùng degree làm proxy, vì không có khái niệm "domain" trong graph algorithms.
- **Color theo domain / backtracking state**: Paper thay đổi màu node khi solver prune domain. Platform không có trạng thái này.
- **Focus + context view**: Paper đề cập navigation, filtering, abstraction cho đồ thị lớn (§7). Platform hiện tại render toàn bộ graph, chưa có zoom-to-subgraph hay filter by metric.
- **"Don't swarm" guidelines cụ thể**: Paper nhấn mạnh tránh overload khi đồ thị lớn (§5, §7). Platform chưa implement clustering hay edge hiding cho đồ thị >1000 node.

---

## 5. Bằng chứng QA

- **Edge width mapping**: 15 cạnh trên graph test có widths từ 1.15px đến 8.00px, tăng dần đều theo weight (xác nhận bằng runtime inspection qua `d._cyreg.cy`).
- **PageRank sizing**: `pagerankNodeSize(score, 0, 1, 36, 54)` → range 36–54px, ổn định qua nhiều re-render sau khi fix memoize.
- **Degree sizing**: degree 2 → 30px, degree 3 → 45px, degree 4 → 60px trên đồ thị vô hướng.
- **Tooltip**: Degree hiển thị mọi lúc; Score + Rank hiển thị khi PageRank active.
- Screenshots lưu tại `%TEMP%\opencode\qa-evidence\`.

---

*Nguồn: paper `paper/cgv.pdf`, diff `git diff HEAD -- frontend/src/components/GraphCanvas.jsx`, plan `.omo/plans/paper-viz-enhancements.md`, QA notes `.omo/notepads/paper-viz-enhancements/learnings.md`.*
