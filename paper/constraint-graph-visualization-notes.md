# Ghi chú kỹ thuật: Constraint Graph Visualization

> **Nguồn:** Anthony Mak — *Constraint Graph Visualization* (Australian National University / National ICT Australia).
> **Tài liệu này là gì:** bản tổng hợp & diễn giải lại (không sao chép nguyên văn) các ý tưởng, kỹ thuật và pseudocode trong paper, được tổ chức lại theo chủ đề để một agent/lập trình viên có thể tra cứu nhanh khi cân nhắc áp dụng vào **Graph Algorithm Platform**.
> **Cách dùng file này:** Phần 1–11 là nội dung gốc của paper (diễn giải lại). Phần 12 là phần quan trọng nhất đối với agent — ánh xạ từng ý tưởng sang bối cảnh dự án cụ thể, chỉ rõ cái gì cài được ngay, cái gì chỉ là nguyên tắc thiết kế, cái gì nên bỏ qua.

---

## 1. Bối cảnh & mục tiêu

Paper bàn về việc trực quan hoá **constraint graph** — đồ thị biểu diễn một bài toán lập trình ràng buộc (Constraint Programming – CP) — nhằm hai mục đích:

- **Correctness debugging:** phát hiện khi chương trình CP chạy sai khác với kỳ vọng.
- **Performance debugging:** tìm điểm nghẽn hiệu năng của solver để tối ưu.

Tác giả điểm qua các cách trực quan hoá CP đã tồn tại trước đó (không phải trọng tâm cài đặt, chỉ là bối cảnh):

- **Search tree**: node = một giá trị được gán cho biến, nhánh = thứ tự solver gán biến theo thời gian → cho cái nhìn lịch sử thực thi.
- **Treemap** của search tree.
- **Ma trận kề / đồng xuất hiện**: cho cái nhìn tĩnh về biến và domain hiện tại dưới dạng bảng.
- **Đồ thị (graph)**: theo Muller, có 4 cách nhìn constraint graph (Propagator Graph View, Single Propagator Graph View, Variable Graph View, Single Variable Graph View).
- Các kỹ thuật khác được nhắc tới: **fisheye/hyperbolic** (nén nhiều phần tử vào màn hình nhỏ, tập trung vào trung tâm), **comic strips** (nhiều khung hình liên tiếp hiển thị cùng lúc để minh hoạ các bước thuật toán), và ý tưởng dùng **agent** để tăng tính thân thiện khi trực quan hoá chương trình.

Paper cũng mô tả **G12** — nền tảng CP quy mô công nghiệp mà tác giả làm việc cùng (ngôn ngữ mô hình hoá Zinc, ngôn ngữ điều khiển/ánh xạ Cadmium, nhiều solver phía sau) — đây chỉ là bối cảnh tổ chức, không có phần cài đặt kỹ thuật cụ thể để tái sử dụng.

---

## 2. Định nghĩa cốt lõi

- **Constraint Network (CN):** `CN = {Variables, Domains, Constraints}` — tập biến, domain (miền giá trị) tương ứng của từng biến, và tập ràng buộc (mỗi ràng buộc là một quan hệ trên một tập con các biến).
- **Constraint Graph:** cách trực quan hoá một CN. Hai thành phần chính — **biến** và **ràng buộc** — có thể được biểu diễn dưới dạng **node** hoặc **edge**, tuỳ theo kiểu view đang chọn.
- Constraint graph có hai khía cạnh cần trực quan hoá:
  - **Tĩnh (structure):** cấu trúc bài toán, kiểu/loại của từng phần tử (có thể lộ ra tính đối xứng của bài toán).
  - **Động (dynamics):** cách bài toán thay đổi trong lúc solver chạy (propagation, backtracking...).
- Ứng dụng không giới hạn ở CP: có thể dùng cho bài toán logic (Prolog), SAT, hoặc **bất kỳ tập quan hệ nào giữa các thực thể**.

---

## 3. Bốn kiểu "view" để hiển thị constraint graph

| View | Node đại diện cho | Edge được vẽ khi nào |
|---|---|---|
| **Variable View** | Biến | Tồn tại một ràng buộc giữa hai biến |
| **Constraint View** | Ràng buộc | Hai ràng buộc có chung ít nhất một biến |
| **Bipartite View** | Cả biến lẫn ràng buộc (2 loại node) | Node ràng buộc nối với node biến nếu ràng buộc đó chứa biến; **không bao giờ** có cạnh biến–biến hay ràng buộc–ràng buộc |
| **Hyperplane View** | Biến | Không phải cạnh, mà một "mặt phẳng"/vùng bao quanh tập biến cùng thuộc một ràng buộc (giống biểu diễn siêu đồ thị kiểu Venn) |

Domain của mỗi biến là một thành phần dữ liệu bổ sung cần thể hiện, không phải là node/edge riêng.

---

## 4. Mã hoá thông tin qua thuộc tính đồ hoạ

**Node:**
- **Kích thước** ↔ kích thước domain của biến (domain lớn → node lớn).
- **Màu sắc** ↔ một thuộc tính/loại bất kỳ của biến hoặc ràng buộc.

**Edge:**
- **Độ dày** ↔ mức độ "bị ràng buộc" giữa hai biến (càng nhiều ràng buộc chung giữa hai biến → cạnh càng dày).
- **Màu sắc** ↔ loại ràng buộc.

Nguyên tắc chung: mỗi thuộc tính đồ hoạ (size/color của node, length/thickness/color của edge) là một "kênh" độc lập có thể gán cho một khía cạnh dữ liệu khác nhau.

---

## 5. Trực quan hoá phần "động" (thay đổi trong lúc solver chạy)

Nguyên nhân gây thay đổi graph: **propagation, backtracking, biến được thoả mãn (satisfied), domain bị thu hẹp**.

Cách thể hiện đơn giản nhất:
- Biến được thoả mãn → **xoá node** đó (và các cạnh nối tới nó).
- Domain thu hẹp → **giảm kích thước node**.
- Solver backtrack → **thêm lại** node/cạnh đã xoá và vẽ lại.
- Propagation → nên thể hiện bằng **animation**: node "nhấp nháy" (blink) trước khi bị xoá hoặc trước khi đổi kích thước, để người dùng nhận ra sự kiện vừa xảy ra thay vì graph "nhảy" đột ngột.

---

## 6. Thách thức khi trực quan hoá đồ thị lớn

Layout đồ thị là bài toán NP-complete, độ phức tạp tăng theo cấp số mũ. Với graph "online" (liên tục thay đổi), cập nhật layout thường xuyên rất tốn kém. Khi số phần tử > ~1000, màn hình khó chứa hết, và nhiều node/cạnh cùng lúc gây chồng lấn, cắt cạnh (edge crossing), khiến người dùng khó hiểu graph. Hai hướng giải quyết chính: **thuật toán layout hiệu quả** + **giảm số phần tử hiển thị**.

### 6.1 Navigation
- Scrollbar, zoom.
- **Overview pane**: bản thu nhỏ của toàn bộ graph, click vào một vị trí trên đó để nhảy tới vùng tương ứng trên graph chính.

### 6.2 Filtering
Lý do lọc: giảm chi phí redraw, giảm cắt cạnh, hoặc đơn giản là người dùng chỉ muốn xem một loại node nhất định.
- Lọc theo thuộc tính node (ví dụ theo subproblem mà biến thuộc về).
- Ẩn bớt cạnh theo tiêu chí (ví dụ: ẩn các cạnh biểu diễn ràng buộc toàn cục vì chúng nối tới mọi node, gây rối).
- **"Grow the graph"**: không hiển thị toàn bộ bài toán ngay từ đầu, chỉ hiện phần đã được solver xử lý.

### 6.3 Abstraction (trừu tượng hoá nhiều tầng)
Giảm số node hiển thị nhưng vẫn cho phép xem chi tiết ở các mức khác nhau. Ví dụ: tầng cao = phần tử ở mức ngôn ngữ mô hình hoá (for-all, predicate...), tầng thấp = biến thực tế bên trong solver (khi mô hình cấp cao được "grounded" xuống biểu diễn cụ thể mà solver hiểu).

### 6.4 Incremental Update & Force-Directed Layout

Tính lại layout toàn bộ graph mỗi lần thay đổi là quá tốn kém → nên dùng thuật toán layout hỗ trợ **cập nhật tăng dần (incremental)**. **Force-directed layout** phù hợp vì:
- Lực đẩy (repulsion) giữa mọi cặp node, lực hút (attraction) giữa các node có liên kết.
- Ở mỗi bước, node dịch chuyển một chút theo tổng lực tác động từ hàng xóm — mang tính tăng dần tự nhiên.
- Khi thêm node mới, **không cần tính lại vị trí các node cũ**.

**Vấn đề:** thuật toán force-directed mặc định đặt node mới ở vị trí ngẫu nhiên → node mất nhiều thời gian "trôi" tới vị trí ổn định, gây giật hình khi có nhiều node được thêm liên tục (trường hợp online visualization).

**Giải pháp:** đặt node mới ngay gần vị trí trung bình của các "hàng xóm" dự kiến, để nó khởi đầu gần vị trí ổn định.

**Thuật toán khởi tạo vị trí cho node biến mới** (diễn giải lại):
```
function initial_position_for_new_variable(v):
    require: đã có ít nhất 1 ràng buộc chứa v (nếu chưa có thì chờ)
    sum_x, sum_y, count = 0, 0, 0
    for each constraint c chứa v:
        for each variable vi tham gia trong c:
            sum_x += vi.x
            sum_y += vi.y
            count += 1
    return (sum_x / count, sum_y / count)   # vị trí = trọng tâm các biến "đồng ràng buộc" với v
```

**Thuật toán khởi tạo vị trí cho node ràng buộc mới** (diễn giải lại):
```
function initial_position_for_new_constraint(c):
    sum_x, sum_y, count = 0, 0, 0
    for each variable vi tham gia trong c:
        for each constraint ci khác cũng chứa vi:
            sum_x += ci.x
            sum_y += ci.y
            count += 1
    if count > 0:
        return (sum_x / count, sum_y / count)  # trọng tâm các ràng buộc "hàng xóm"
    else:
        return random_position()  # không có ràng buộc hàng xóm nào để tham chiếu
```

Ngoài ra, paper đề cập một điểm vận hành: khi dữ liệu graph mới liên tục đổ về, nên **tạm dừng (freeze) thread layout** trước khi xử lý một batch dữ liệu mới, thay vì cập nhật layout liên tục theo từng thay đổi nhỏ — để đảm bảo hiệu năng.

### 6.5 Clustering

Hai kiểu clustering:
1. Đặt các node "giống nhau" lại gần nhau về khoảng cách Euclid → giúp lộ ra cấu trúc.
2. **Gộp** một nhóm node giống/gần nhau thành **một node đại diện duy nhất** → giảm số node thật sự hiển thị, tăng khả năng hiểu graph và giảm chi phí render.

Yêu cầu bắt buộc: cluster phải **cập nhật động** theo thời gian vì graph gốc có thể thay đổi liên tục.

#### 6.5.1 Hierarchical clustering cơ bản (offline)

Ý tưởng: mỗi node ban đầu là một cluster đơn (singleton). Ở mỗi bước, gộp **hai cluster gần nhau nhất** thành một cluster cha (tạo thành một cây con). Lặp lại tới khi tất cả gộp thành **một cây duy nhất (dendrogram)**. Gốc = cluster chứa toàn bộ node; lá = từng node riêng lẻ chưa gộp; các mức cắt ở giữa cho ra các độ chi tiết (granularity) khác nhau.

**Hạn chế:** không incremental (giả định biết trước toàn bộ node), không online (không xử lý được khi node bị xoá sau đó).

#### 6.5.2 Online Hierarchical Clustering (bản cải tiến, có thể triển khai)

Vì chạy lại toàn bộ clustering mỗi khi graph đổi là quá tốn kém, cần một thuật toán **incremental/online**. Cách tiếp cận tham khảo (Ribert & Lecourtier):
- Khi một node được **thêm** vào dendrogram: chỉ "cắt" và tính lại phần dendrogram **bị ảnh hưởng** (thay vì toàn bộ) — quá trình này gọi là **Repair**. Lý do cần Repair: sau khi thêm node, khoảng cách giữa một số cluster có thể thay đổi (ngắn hơn hoặc dài hơn).
- Khi một node bị **xoá**: xử lý tương tự — gỡ node khỏi dendrogram rồi Repair vùng bị ảnh hưởng.

**Vấn đề nghẽn cổ chai:** tìm cặp cluster gần nhau nhất liên tục. Giải pháp được chọn: kỹ thuật **Conga Line** (Eppstein) — được chọn thay vì phương pháp "FastPair" nhanh hơn, vì Conga Line hợp/scale cấu trúc dữ liệu tốt hơn khi số node tăng, phù hợp với graph có node bị xoá liên tục (không chỉ thêm).

**Hàm khoảng cách** giữa hai đỉnh (dùng để xác định "gần nhau"):
- Nếu không có cạnh nối 2 đỉnh → khoảng cách = vô hạn/không xác định (không gộp trực tiếp).
- Nếu có cạnh → `d = 1 / (s × (c1 + c2))`
  - `s` = độ mạnh của cạnh (ví dụ số ràng buộc / trọng số giữa 2 đỉnh).
  - `c1, c2` = độ kết nối (in-degree + out-degree) của mỗi đỉnh.
  - Ý nghĩa: cạnh càng mạnh và/hoặc hai đỉnh càng kết nối nhiều → khoảng cách càng nhỏ → được gộp cluster trước.

**Vòng lặp thuật toán clustering online** (diễn giải lại, không copy nguyên văn):
```
maintain dendrogram, congaline, N (ngưỡng batch)
initial_clustering_done = false

loop khi có sự kiện thêm/xoá node:
    if not initial_clustering_done:
        if so_luong_node_hien_tai > N:
            PerformInitialClustering()   # chạy 1 lần: build Conga Line + hierarchical clustering đầy đủ
            initial_clustering_done = true
    else:
        cập nhật Conga Line với node vừa thêm/xoá
        đánh dấu node vào danh sách "pending_added" hoặc "pending_deleted"
        if so_luong_thay_doi_pending > N:      # xử lý theo batch, không theo từng sự kiện
            for each node in pending_deleted:
                gỡ node khỏi dendrogram → Repair()
            for each node in pending_added:
                dùng Conga Line tìm cluster gần nhất → chèn node vào dendrogram → Repair()
            cập nhật lại hiển thị cluster trên UI từ dendrogram mới
            clear pending lists

function PerformInitialClustering():
    khởi tạo Conga Line
    chạy hierarchical clustering cơ bản (dùng Conga Line để tìm cặp gần nhất mỗi bước,
                                          dùng công thức khoảng cách d ở trên)
    cập nhật hiển thị cluster trên UI
```

#### 6.5.3 Clustering theo ngữ nghĩa bài toán (ý tưởng, chưa có thuật toán cụ thể)

Ngoài clustering theo khoảng cách chung, có thể tận dụng cấu trúc riêng của bài toán CP — ví dụ nhóm các biến thuộc cùng một mảng/predicate/quantifier trong mô hình gốc (Zinc) lại gần nhau, hoặc gộp chúng thành một node. Đây chỉ là hướng phát triển được đề cập, **không có thuật toán chi tiết** trong paper.

---

## 7. Kiến trúc & giao thức của công cụ gốc (chỉ để tham khảo bối cảnh, không cần tái tạo)

**3 chế độ hiển thị** mà một công cụ trực quan hoá graph có thể có:
- **Offline:** chỉ vẽ sau khi toàn bộ dữ liệu đã tính xong.
- **Online:** node/cạnh được thêm dần khi dữ liệu chảy về (đây là chế độ công cụ của họ dùng).
- **Interactive Online:** giống Online, nhưng tương tác trên giao diện trực quan hoá cũng **quay ngược lại thay đổi trạng thái** của chương trình gốc (2 chiều) — họ để dành cho tương lai.

**Kiến trúc MVC:**
- Model = class `ConstraintGraph` (bên trong có sub-class `Variable`, `Constraint`).
- View = class `Visualizer` (dùng thư viện Jung + một module Clustering riêng).
- Controller = chương trình chính do lập trình viên ứng dụng viết, chịu trách nhiệm parse lệnh đầu vào rồi khởi tạo Model/View.
- Mục tiêu thiết kế: lập trình viên dùng API chỉ cần thao tác trên object Model (`ConstraintGraph`); `Visualizer` gắn với nó sẽ **tự động** lo layout + render.

**Giao thức lệnh dạng text** (qua stdin hoặc socket, dùng riêng cho công cụ Java độc lập của họ — chỉ liệt kê để biết, không cần áp dụng vào REST API hiện có):
`ADD VAR`, `DEL VAR`, `ADD CON`, `DEL CON`, `CHG DOMAIN`, `SLEEP`, và cặp `BATCHBEGIN...BATCHEND` để gộp nhiều lệnh add/delete, tránh hiển thị graph ở trạng thái "lưng chừng" không nhất quán.

**Công nghệ họ dùng:** Java + thư viện **Jung** (mã nguồn mở, hỗ trợ cập nhật tăng dần), layout force-directed đơn giản, thiết kế đa luồng (tách thread render và thread parse lệnh). Họ thử nghiệm bằng cách tích hợp với solver SAT "Dew_Satz" trên bài toán "hgen8" (một trong các bài chưa có lời giải nhỏ nhất tại cuộc thi SAT 2002), minh hoạ cả 3 view (Variable/Constraint/Bipartite). Trong ví dụ minh hoạ, kích thước node được dùng để biểu diễn **tần suất backtrack** trên biến đó, thay vì domain size.

---

## 8. Ý tưởng "Agent" hỗ trợ điều hướng (đề xuất tương lai, chưa cài đặt)

Vấn đề: solver chạy bài toán lớn sinh ra rất nhiều sự kiện mức thấp (biến được gán, mệnh đề bị subsume, backtrack...), người dùng khó xác định điều gì thực sự quan trọng, và khó điều hướng graph lớn.

Ý tưởng: một "agent" đứng giữa **sự kiện mức thấp** (từ solver) và **hành động mức cao** của người dùng (đổi viewport, đổi kiểu view/metaphor, đổi tham số clustering/filtering...) — agent sẽ **học** cách ánh xạ sự kiện mức thấp sang hành động mức cao phù hợp, để tự động lọc/điều hướng, giúp bộc lộ thông tin hữu ích nhất mà không cần người dùng tinh chỉnh thủ công. Đây là **ý tưởng đề xuất**, chưa được cài đặt trong công cụ mà paper mô tả.

---

## 9. Hướng phát triển tương lai (theo paper gốc)

- Dùng thông tin cấu trúc nội tại của bài toán CP để cải thiện layout (không chỉ dựa vào force-directed chung chung).
- Thử các thuật toán layout khác ngoài spring/force-directed (vd. conjugate gradient) để cải thiện tốc độ & thẩm mỹ.
- Tích hợp phương pháp hierarchical clustering "data mining" mà họ đang thử nghiệm vào phiên bản kế tiếp.
- Khám phá thêm các phương pháp ML khác cho clustering và tương tác người dùng.
- Cài đặt ý tưởng Agent ở Phần 8.
- Khám phá chế độ Interactive Online nếu có nhu cầu.

---

## 10. Kết luận (tóm tắt paper)

Paper trình bày các phép ẩn dụ đồ hoạ (graphic metaphors) để trực quan hoá constraint graph, cùng kỹ thuật clustering để mở rộng quy mô hiển thị. Một công cụ đã được xây dựng, hiện thực các tính năng cơ bản mô tả trong bài. Dù trọng tâm là chương trình CP, tác giả cho rằng ý tưởng áp dụng được cho chương trình logic, bài toán SAT, và **bất kỳ mối quan hệ nào giữa một tập thực thể**.

---

## 11. Khảo sát công cụ liên quan (bối cảnh, không cần cài đặt)

| Công cụ | Điểm nổi bật | Hạn chế được nêu |
|---|---|---|
| DPvis | Vẽ interaction graph + search tree; time-travel bằng cách click node trên search tree; mã hoá thông tin ràng buộc qua màu/hình dạng cạnh | Chạy theo bước, không real-time; chỉ dành cho SAT (domain size = 2) |
| Eclipse (CP platform) | Search tree, nhiều kiểu hiển thị biến (gantt chart, matrix, desktop metaphor) | Không có constraint graph view |
| CLPGUI | Search tree + finite-domain variable view 2D/3D; dùng annotation để cấu hình cả phần hiển thị lẫn GUI | — |
| Oz Explorer | Search tree; hỗ trợ "user guided search"; dùng recomputation distance để đánh đổi bộ nhớ lấy thời gian | — |
| VIFID/TRIFID | Cách mới để biểu diễn domain size và tiến hoá của biến finite-domain | — |
| ILOG | Có API đồ hoạ | Chỉ là API vẽ chung, không chuyên cho logic/CP |

---

## 12. Ánh xạ vào **Graph Algorithm Platform** (quan trọng nhất — dùng để cài đặt)

### 12.1 Khác biệt domain cần lưu ý trước

Paper nói về **constraint graph của một CP solver** (biến, domain, ràng buộc, propagation, backtrack). Project hiện tại là **Graph Algorithm Platform** — trực quan hoá kết quả các thuật toán đồ thị cổ điển (Dijkstra, MST, BFS/DFS, PageRank, Coloring, Louvain, Clique) trên đồ thị `Vertex`/`Edge` thông thường, không có khái niệm "biến/domain/ràng buộc" hay "solver đang chạy propagation". Vì vậy **không nên** port nguyên khái niệm CP sang, mà chỉ lấy các **kỹ thuật trực quan hoá đồ thị tổng quát**.

### 12.2 Bảng ánh xạ khái niệm

| Khái niệm trong paper (CP) | Không có tương đương trực tiếp trong project? | Gợi ý ánh xạ trong Graph Algorithm Platform |
|---|---|---|
| Variable | ❌ | `Vertex` |
| Constraint | ❌ | `Edge` (có `weight`) |
| Domain size | ✅ (không có) | Kết quả số từ thuật toán: PageRank score, degree, khoảng cách Dijkstra... dùng để set node size |
| Propagation / backtrack (solver runtime event) | ✅ (không có runtime CP solver) | Có thể ánh xạ sang **các bước thực thi thuật toán** (BFS/DFS visiting order, Dijkstra relaxation, Bron-Kerbosch backtracking khi tìm clique) nếu muốn animation từng bước |
| Bipartite View / Hyperplane View (biến vs ràng buộc là 2 loại node) | ✅ (không cần) | Không áp dụng — project chỉ có 1 loại thực thể đồ hoạ chính (vertex), edge chỉ là quan hệ, không cần trở thành node riêng |

### 12.3 Phần **có pseudocode rõ ràng, cài đặt được ngay**

1. **Thuật toán đặt vị trí node mới (mục 6.4, Algorithm 1 & 2 diễn giải lại ở trên)**
   - **Khi nào cần:** khi người dùng thêm đỉnh/cạnh vào một đồ thị *đang* hiển thị trên canvas mà không muốn Cytoscape.js vẽ lại toàn bộ layout (liên quan UC-02-3 "Tạo đồ thị thủ công", hoặc tính năng "grow graph" nếu sau này cho phép build đồ thị dần dần).
   - **Cách áp dụng:** thay vì để Cytoscape đặt node mới ở vị trí ngẫu nhiên rồi chạy lại `cose`/`fcose`, tính trước vị trí = trọng tâm các đỉnh hàng xóm hiện có, rồi mới chạy layout cục bộ (`layout({ name: 'cose', animate: true })` chỉ trên phần thay đổi).
   - **Ngôn ngữ:** JS/TS phía frontend (nơi Cytoscape.js chạy).

2. **Online Hierarchical Clustering (mục 6.5.2, Algorithm 3 diễn giải lại ở trên)**
   - **Khi nào cần:** đồ thị chạm gần ngưỡng tối đa của PRD (10.000 đỉnh / 50.000 cạnh) — cần gộp cụm để người dùng không bị choáng bởi quá nhiều node.
   - **Cách áp dụng:** implement như một **backend service** (Java, cạnh `GraphService`/`JGraphT`), trả về kết quả dạng dendrogram hoặc danh sách cluster kèm mức chi tiết, frontend Cytoscape.js chỉ vẽ node đại diện cho từng cluster; cho phép "expand" một cluster để lộ ra node con.
   - **Lưu ý điều chỉnh công thức khoảng cách:** công thức gốc `d = 1 / (s × (c1 + c2))` dùng "độ mạnh ràng buộc" — với project này có thể thay `s` bằng `edge.weight` (đã có sẵn trong domain model `Edge`), và `c1, c2` bằng degree thật của từng `Vertex`.
   - **Độ ưu tiên:** đây là tính năng *nâng cao*, không nằm trong danh sách UC hiện tại của PRD — nên đề xuất như một mục bổ sung nếu muốn, không phải yêu cầu bắt buộc.

### 12.4 Phần chỉ là **nguyên tắc thiết kế UI** (không có code cụ thể để "cài", mà là lựa chọn khi build Cytoscape.js)

- **Node size** ↔ PageRank score (UC-03-13/14), degree, hoặc giá trị trung gian trong thuật toán.
- **Node/Edge color** ↔ tô path (Dijkstra/A\*/Bellman-Ford), cạnh MST (Kruskal/Prim), community id (Louvain), clique membership — đúng như UC-03-18 "Xem kết quả Visualization" đã mô tả.
- **Overview pane / filtering / abstraction theo tầng** ↔ áp dụng khi hiển thị đồ thị lớn hoặc kết quả Louvain community (ẩn bớt cạnh nội-cộng-đồng, chỉ hiện cạnh liên-cộng-đồng ở mức tổng quan, v.v.).
- **Force-directed layout nói chung** ↔ Cytoscape.js đã có sẵn (`cose`, `fcose`, `cola`) — paper chỉ có giá trị để **giải thích lý do lựa chọn** layout này trong báo cáo/luận văn, không cần code thêm.

### 12.5 Phần **không liên quan / nên bỏ qua**

- 4 kiểu view Variable/Constraint/Bipartite/Hyperplane View — đặc thù cho biến/ràng buộc CP, không có ý nghĩa với đồ thị vertex/edge thông thường.
- Giao thức lệnh text `ADD VAR / DEL CON / CHG DOMAIN / BATCHBEGIN...` — project đã có REST API + JSON, không cần giao thức riêng.
- Thư viện Jung (Java) — project đã dùng JGraphT (backend) + Cytoscape.js (frontend), không cần đưa Jung vào.
- Ý tưởng "Agent học ánh xạ sự kiện" (mục 8) — mang tính nghiên cứu/tương lai, vượt phạm vi một đồ án; có thể nhắc tới trong phần "hướng phát triển" của báo cáo nhưng không cần cài đặt.

---

## 13. Danh mục tham khảo gốc (rút gọn, chỉ giữ tên tác giả/tiêu đề/năm để tra cứu)

- Anbulagan & J. Slaney — *Lookahead saturation with restriction for SAT*, CP 2005.
- A. E. Arnaud Ribert & Y. Lecourtier — *An incremental hierarchical clustering*, Vision Interface 1999. *(nguồn cho ý tưởng Repair/dendrogram động ở mục 6.5.2)*
- H. Biermann & R. Cole — *Comic strips for algorithm visualization*, 1999.
- M. Carro & M. Hermenegildo — *Some design issues in the visualization of constraint logic program execution*, 1997.
- M. Carro & M. V. Hermenegildo — *VIFID/TRIFID tool*, 2000.
- R. Dechter — *Constraint Networks*, Encyclopedia of AI, 1992.
- E.-M. Dieringer & C. Sinz — *DPvis*, SAT 2005.
- D. Eppstein — *Fast hierarchical clustering and other applications of dynamic closest pairs*, SODA 1998. *(nguồn thuật toán Conga Line dùng ở mục 6.5.2)*
- R. C. Francois Fages, Sylvain Soliman — *CLPGUI*, 2004.
- G12 Official Website.
- D. Lalanne & P. Pu — *Interactive problem solving via algorithm visualization*, 2000.
- M. S. Marshall, I. Herman, G. Melançon — *An object-oriented design for graph visualization*, 2001.
- R. Miraftabi — *Intelligent agents in program visualizations*, 2001.
- T. Müller — *Practical investigation of constraints with graph views*, 1999.
- P. Mutzel & P. Eades — *Graphs in software visualization - introduction*, 2001.
- O. Novák — *Visualization of large graphs* (Master's thesis), 2002.
- G. Roessling — *ANIMAL-FARM*, PhD thesis.
- R. Sablowski & A. Frick — *Automatic graph clustering*, Graph Drawing 1996.
- C. Schulte — *Oz Explorer*, ICLP 1997.
