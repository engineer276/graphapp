# ARGA — Graphs, Constraints, and Search for the Abstraction and Reasoning Corpus

> Tài liệu này tóm tắt đầy đủ, có cấu trúc nội dung bài báo arXiv:2210.09880v2 (AAAI 2023) để một AI agent có thể hiểu toàn bộ hệ thống ARGA mà không cần đọc lại PDF gốc.

## 0. Thông tin bài báo

- **Tiêu đề:** Graphs, Constraints, and Search for the Abstraction and Reasoning Corpus
- **Tác giả:** Yudong Xu, Elias B. Khalil, Scott Sanner — University of Toronto
- **Hội nghị:** AAAI 2023
- **arXiv:** 2210.09880v2 [cs.AI]
- **Mã nguồn:** https://github.com/khalil-research/ARGA-AAAI23

## 1. Bài toán và động lực

- **ARC (Abstraction and Reasoning Corpus)** do Chollet đề xuất năm 2019, gồm 1000 tác vụ suy luận dạng ảnh lưới (grid). Mỗi tác vụ có 2–5 cặp ví dụ (input–output) làm "training", và cần suy ra một "chương trình" (procedure) áp dụng đúng cho cặp "test" ẩn.
- ARC khó với machine learning thuần túy vì đòi hỏi **khái quát hóa rộng** và **học từ rất ít ví dụ (few-shot)**.
- Cuộc thi Kaggle 2020 (>900 đội) chỉ đạt tối đa **20% accuracy** trên tập test ẩn; đội hạng nhất còn không giải được 2/3 ví dụ minh họa đơn giản trong Hình 1 của bài báo.
- **Luận điểm cốt lõi:** con người giải ARC bằng cách suy luận trên **đối tượng (object)** — theo Acquaviva et al. (2021), một nửa số cụm từ con người dùng khi mô tả cách giải ARC bằng ngôn ngữ liên quan đến việc *phát hiện đối tượng*. Vì vậy cách tiếp cận **object-centric** (hướng đối tượng) là hướng đầy hứa hẹn nhưng chưa được khai thác đúng mức trước ARGA.

### 3 loại tác vụ ARC minh họa (Hình 1)
1. **Object recoloring** (đổi màu đối tượng): đổi màu các đối tượng xám kích thước 6 thành đỏ, các đối tượng xám khác thành xanh dương.
2. **Object movement** (di chuyển đối tượng): di chuyển các cột đỏ lên trên cho đến khi chạm vào đối tượng xanh dương.
3. **Object augmentation** (mở rộng đối tượng): kéo dài các đối tượng kích thước 1 về phía đối tượng xanh lá cho đến khi chạm nhau.

## 2. ARGA — Ý tưởng thiết kế tổng thể

ARGA = **Abstract Reasoning with Graph Abstractions**, một framework 2 giai đoạn:

1. **Graph abstraction stage**: chuyển ảnh lưới 2D thành (nhiều) **đồ thị vô hướng** biểu diễn đối tượng và quan hệ giữa chúng (lấy cảm hứng từ cách biểu diễn bàn cờ Go — Graepel et al. 2001).
2. **Solution synthesis stage**: dùng **tìm kiếm có hướng dẫn bởi ràng buộc (constraint-guided search)** trên không gian đồ thị trừu tượng để tìm ra chuỗi phép biến đổi (chương trình) giải quyết tác vụ, biểu diễn bằng một **DSL (Domain Specific Language) quan hệ** riêng của ARGA.

4 trụ cột thiết kế:
- **Representation (biểu diễn):** ảnh → đồ thị đối tượng thay vì pixel rời rạc.
- **Structure (cấu trúc):** DSL dựa trên logic bậc một (first-order logic) → chương trình dễ hiểu, diễn giải được (không phải hộp đen như neural network).
- **Search (tìm kiếm):** tìm kiếm cây đầy đủ (complete tree search) — nếu tồn tại chương trình đúng trong DSL thì thuật toán sẽ tìm ra được (given đủ thời gian).
- **Constraints (ràng buộc):** các ví dụ training không chỉ cho biết chương trình đúng làm gì mà còn cho biết nó **không nên làm gì** (ví dụ: đối tượng không được di chuyển vị trí) → dùng để cắt tỉa (prune) không gian tìm kiếm tổ hợp rất lớn.

Các kỹ thuật tăng tốc: **constraint acquisition**, **state hashing**, **Tabu search**.

### Điểm mạnh được nêu ra
- **Extensibility & Modularity:** mỗi thành phần (graph abstraction, filter, transformation, search strategy, constraint acquisition) có thể mở rộng độc lập.
- **Computational Efficiency:** trên tập 160 tác vụ object-centric, khi ARGA tìm ra lời giải, số node cây tìm kiếm được duyệt **ít hơn ~3 bậc độ lớn (1000×)** so với đội vô địch Kaggle.
- **Effectiveness:** DSL của ARGA chỉ có **4 base filters + 11 transformations** (nhỏ hơn nhiều so với DSL của đội Kaggle), nhưng vẫn giải được **57/160** tác vụ, chỉ kém đội Kaggle (64/160) một chút.

## 3. Graph Abstraction (Biểu diễn đồ thị)

### 3.1 Object Types (Bảng 1)
| Ký hiệu | Ý nghĩa |
|---|---|
| `i ∈ Image` | ảnh lưới 2D |
| `p ∈ Pixel` | một pixel trên ảnh |
| `g ∈ Graph` | đồ thị trừu tượng |
| `n ∈ Node` | một node trong đồ thị (đại diện một đối tượng) |
| `e ∈ Edge` | cạnh trong đồ thị |
| `c ∈ Color` | màu (kể cả màu nền — background) |
| `s ∈ Size` | kích thước node (số pixel) |
| `d ∈ Direction` | hướng trong ảnh 2D |
| `pa ∈ Pattern` | một mẫu hình (pattern) tìm thấy trên ảnh |
| `t ∈ Type` | kiểu tổng quát (bất kỳ loại nào ở trên) |

Các type được dùng như vị từ 1 ngôi (unary predicate), ví dụ `Node(n)` đúng khi và chỉ khi `n ∈ Node`.

### 3.2 Object Relations (quan hệ 2 ngôi — Bảng 2, đầy đủ ở Bảng 6 phần phụ lục)
| Quan hệ | Ý nghĩa |
|---|---|
| `containsNode(Graph, Node)` | đồ thị chứa node |
| `containsPixel(Node, Pixel)` | node chứa pixel |
| `edgeSource(Node, Edge)` / `edgeTarget(Edge, Node)` | node là nguồn/đích của cạnh |
| `direction(Edge, Direction)` | hướng của cạnh |
| `overlap(Node, Node)` | hai node chồng lấn (overlap) nhau |
| `neighbor(Node, Node)` | tồn tại cạnh nối giữa hai node |
| `color(Node, Color)` | màu của node |
| `size(Node, Size)` | kích thước (số pixel) của node |
| `Rel(Type, Type)` | quan hệ tổng quát (bất kỳ quan hệ nào ở trên) |

### 3.3 Định nghĩa hình thức
- Một ảnh `i` được đặc tả hoàn toàn bởi tập pixel `p` của nó.
- Đồ thị trừu tượng `g` gồm tập node `n`; mỗi node `n` đại diện một **đối tượng** được phát hiện trong ảnh gốc theo quy tắc của phép trừu tượng hóa (graph abstraction) đang dùng (ví dụ: "các pixel không đen liền kề cùng màu tạo thành một node").
- Có **nhiều cách** để định nghĩa mapping ảnh → đồ thị (nhiều graph abstraction khác nhau), tương ứng với nhiều định nghĩa khác nhau về "thế nào là một đối tượng". Vì các đồ thị sinh ra từ các abstraction khác nhau đều có cùng cấu trúc nền tảng, nên có thể mở rộng không gian lời giải đáng kể **mà không cần sửa DSL**.

### 3.4 Hai phép trừu tượng hóa cụ thể (dùng trong thực nghiệm)
1. **Non-background single-color connected pixels**: một đối tượng (node) = tập pixel liền kề (connected — kể cả chéo, theo lưới 2D) có cùng màu và khác màu nền. (Thuật toán chi tiết ở Algorithm 1, phần phụ lục.)
2. **Non-background single-color vertically-connected pixels**: một đối tượng = tập pixel **liền kề theo chiều dọc** có cùng màu, khác màu nền.

**Ví dụ minh họa tính cần thiết của đa-abstraction** (Hình 1, tác vụ giữa — "object movement"): nếu chỉ coi đối tượng là "pixel liền kề cùng màu" thì các cột đỏ ở các cột khác nhau có thể bị gộp nhầm; thực tế chúng là các đối tượng khác nhau vì chịu phép biến đổi khác nhau trong output. → cần định nghĩa đối tượng theo chiều dọc riêng biệt.

### 3.5 Overlapping Objects (đối tượng chồng lấn)
- Biểu diễn của ARGA cho phép **một pixel thuộc về nhiều node cùng lúc**, vì các đối tượng có thể chồng lấn lên nhau khi áp dụng chuỗi phép biến đổi.
- Nhờ đó hệ thống có tri thức tiên nghiệm về **object persistence** (đối tượng vẫn được theo dõi như một thể thống nhất dù bị che khuất một phần).

## 4. Graph DSL cho ARC

DSL "lifted relational" (quan hệ, nâng cấp/tổng quát hóa) xây dựng trên các type/relation ở trên. DSL dùng để: (a) mô tả ngôn ngữ filter để khớp mẫu node, (b) xác định tham số cho phép biến đổi, (c) thực hiện phép biến đổi trên đồ thị trừu tượng.

### 4.1 Filters (bộ lọc chọn node)
Ngữ pháp cơ bản (tập con của first-order logic):
```
Filter(x) ::= Type(x)
            | Filter(x) ∧ Filter(x)
            | Filter(x) ∨ Filter(x)
            | ¬Filter(x)
            | ∃y Rel(x,y) ∧ Filter(y)
            | ∃y Rel(y,x) ∧ Filter(y)
            | ∀y Rel(x,y) ⟹ Filter(y)
            | ∀y Rel(y,x) ⟹ Filter(y)
            | Rel(x,c)   [c là hằng số]
            | Rel(c,x)   [c là hằng số]
```

**4 base filters (Bảng 7, phụ lục):**
| Filter | Mô tả |
|---|---|
| `filterByColor(Node, Color)` | true nếu Node có màu Color |
| `filterBySize(Node, Size)` | true nếu Node có kích thước Size |
| `filterByNeighborColor(Node, Color)` | true nếu Node có neighbor màu Color |
| `filterByNeighborSize(Node, Size)` | true nếu Node có neighbor kích thước Size |

**Ví dụ filter cụ thể:**
```
filterBySize6(n)      ≡ Node(n) ∧ size(n, 6)
filterByColorGrey(n)  ≡ Node(n) ∧ color(n, grey)
neighborsAllBlue(n)   ≡ Node(n) ∧ ∀y Neighbor(n,y) ⟹ color(y, blue)
```

### 4.2 Transformations (phép biến đổi)
Dùng để sửa các quan hệ (relation values) của node đã được filter chọn ra.

**Một số transformation tiêu biểu (Bảng 3, đầy đủ ở Bảng 8):**
| Transformation | Mô tả |
|---|---|
| `updateColor(Node, Color)` | cập nhật màu Node |
| `move(Node, Direction)` | dịch chuyển 1 pixel theo hướng Direction |
| `moveMax(Node, Direction)` | dịch chuyển theo Direction đến khi va chạm node khác |
| `rotate(Node)` | xoay Node theo chiều kim đồng hồ |
| `fillRectangle(Node, Color)` | tô màu các node nền trong hình chữ nhật bao quanh Node |
| `hollowRectangle(Node, Color)` | tô màu tất cả node trong hình chữ nhật bao quanh Node |
| `addBorder(Node, Color)` | thêm pixel viền quanh Node |
| `insertPattern(Node, Pattern)` | chèn Pattern tại Node |
| `mirror(Node, Pixel, Direction)` | lấy đối xứng Node quanh Pixel theo Direction |
| `extend(Node, Direction)` | thêm pixel mở rộng Node theo Direction |
| `flip(Node, Direction)` | lật Node tại chỗ theo hướng |
| `transform(Node, v1,...,vk)` | transformation tổng quát với k tham số |

**Ví dụ định nghĩa formal của `updateColor`:**
```
updateColor(n: Node, c: Color)
  → color(n,c) ∧ ¬color(n,c′)   ∀c′ ∈ Color, c′ ≠ c
```
(gán `color(n,c)=True` và `color(n,c′)=False` với mọi màu khác).

### 4.3 Dynamic Parameter Transformations (tham số động)
- Có tác vụ mà tham số biến đổi **không thể xác định tĩnh** (ví dụ Hình 5: màu đích của một node xám phụ thuộc vào màu của đối tượng kích thước-1 lân cận nó, khác nhau giữa các ví dụ training).
- Giải pháp: **parameter binding functions** — sinh tham số động dựa trên ngữ cảnh của node.

Ngữ pháp `Param(x, v)`:
```
Param(x,v) ::= v = c                                  [c là hằng số]
             | Rel(x,v)
             | Rel(v,x)
             | ∃y Rel(x,y) ∧ Filter(y) ∧ Param(y,v)
             | ∃y Rel(y,x) ∧ Filter(y) ∧ Param(y,v)
```
- `Param(x,v)` **không** áp filter lên `x` (vì `x` được cho trước, không bị ràng buộc thêm).
- Ngữ nghĩa: `Param(x,v)` trả về **tất cả giá trị v khả dĩ**; nếu không có v nào khớp → biến đổi là *no-op* (không làm gì); nếu có nhiều v khớp → chọn **v đầu tiên theo thứ tự xác định (deterministic order)**.
- Trong thực tế, các `Param` thành công thường ứng với ánh xạ có tính **hàm số (functional)** — vì `Color` là quan hệ injective — dù ngữ pháp không giới hạn trước điều này.
- Trường hợp tĩnh (`Param(x,v) ≡ v = blue`) là trường hợp đặc biệt: bỏ qua x, luôn trả hằng số.

**Ví dụ phức tạp hơn:**
```
bindSize1NeighborColor(x, v) ≡ ∃y neighbor(x,y) ∧ size(y,1) ∧ Color(y,v)
```
→ trả về màu `v` của neighbor có kích thước 1 pixel của `x`. Dùng để giải Hình 5: filter node xám (`filterByColorGrey`), rồi cập nhật màu (`updateColor`) với tham số động lấy từ `bindSize1NeighborColor`.

### 4.4 Full Operation (phép toán đầy đủ — kết hợp filter + transform + parameter bindings)
Cho một filter, một transformation, và k parameter binding `Param_i(x,v)` (i=1..k):
```
for each n ∈ Node:
    if filter(n):
        v_i ← {v | Param_i(n, v)}   for i = 1..k
        transform(n, v_1, ..., v_k)
```
(`←` chọn giá trị duy nhất một cách xác định nếu tập nghiệm có >1 phần tử)

Ví dụ Hình 5 cần: `filterByColorGrey` + `updateColor` + `bindSize1NeighborColor`. Ví dụ Hình 3 (không cần tham số động) thì Param chỉ trả hằng số tĩnh.

## 5. Solution Synthesis (Tổng hợp lời giải)

Mục tiêu: có DSL + ảnh đã trừu tượng hóa → tìm kiếm chương trình đúng. Không gian tìm kiếm rất lớn dù đã trừu tượng hóa → cần **cắt tỉa (pruning)** thông minh.

### 5.1 Search Strategy — Greedy Best-First Search
- Tác vụ `t` có `m` cặp training `{input_i, output_i}`.
- Mỗi **node của cây tìm kiếm** chứa tập đồ thị `{g_input_i}` — là kết quả của `input_i` sau khi trừu tượng hóa và áp dụng chuỗi Full Operation `(o_1,...,o_k)`. Trường hợp `k=0` là root (chưa áp dụng gì).
- **Mở rộng (expand) một node:** tìm tập tất cả full operation hợp lệ `O`; với mỗi `o ∈ O`, áp dụng lên `{g_input_i}` để được `{g'_i}`, thêm node mới vào cây tìm kiếm, gắn chuỗi operation `(o_1,...,o_k,o)`.

### 5.2 Heuristic Function
- Với mỗi node cây tìm kiếm, tái tạo ảnh 2D tương ứng từ `{g_input_i}`, so sánh với `{output_i}` bằng **điểm phạt theo pixel** (Bảng 9):

| Actual (thực tế) | Predicted (dự đoán) | Penalty |
|---|---|---|
| Background | Non-background | 2 |
| Non-background | Background | 2 |
| Non-background | Non-background sai màu | 1 |
| Non-background | Non-background đúng màu | 0 |
| Background | Background | 0 |

- Node có tổng điểm phạt **thấp nhất** được chọn để mở rộng tiếp (best-first).

### 5.3 Constraint-Guided Search
- **Ý tưởng:** ví dụ training đã giải xong cho biết cả những gì chương trình **không nên làm**. Ví dụ: trong Hình 1 (trái), các đối tượng không đổi vị trí → định nghĩa ràng buộc `positionUnchanged`, thỏa mãn khi node trước/sau biến đổi có cùng tập pixel. Mọi transformation làm thay đổi pixel của node sẽ bị **prune** khỏi cây tìm kiếm bởi ràng buộc này.
- Ràng buộc được biểu diễn bằng **cùng ngôn ngữ** đã định nghĩa (filter/relation), ví dụ:
```
positionUnchanged(n: Node, n': Node) ≡
    ∀p ∈ P: containsPixel(n,p) ≡ containsPixel(n',p)
```
- **Cơ chế cắt tỉa:** Cho tập ràng buộc `C` phải thỏa, một full operation `o` (filter `f`, transform `t`) tạo ra `n → n'`. Nếu tồn tại `c ∈ C` mà `c(n,n') = False` → nhánh cây do `o` sinh ra bị **prune**.

**3 ràng buộc ví dụ (Bảng 10):**
| Constraint | Mô tả |
|---|---|
| `positionUnchanged(Node, Node)` | node không đổi vị trí sau biến đổi |
| `colorUnchanged(Node, Node)` | node không đổi màu sau biến đổi |
| `sizeUnchanged(Node, Node)` | node không đổi kích thước sau biến đổi |
| `constraint(Node, Node)` | dạng ràng buộc tổng quát |

### 5.4 Constraint Acquisition (thu nhận ràng buộc tự động)
Lấy cảm hứng từ **ModelSeeker** (Beldiceanu & Simonis 2012) và **Inductive Logic Programming** (Lallouet et al. 2010).

Thuật toán:
1. Trừu tượng hóa cả ảnh output `{output_i}` giống cách làm với input, thu được `{g_output_i}`.
2. Với mỗi full operation `o ∈ O`, áp filter `f` của nó lên cả `g_input_i` và `g_output_i` để lấy các cặp `(n_in, n_out)`.
3. Với mỗi ràng buộc ứng viên `c`: nếu `c(n_in, n_out) = True` cho **tất cả** cặp tìm được bởi filter `f` → ràng buộc `c` được xác nhận là **phải thỏa** đối với mọi node được chọn bởi filter `f`.
4. Mọi full operation `(f, t)` vi phạm `c` sẽ bị loại khỏi tìm kiếm.

### 5.5 Hashing
- Nhiều chuỗi phép biến đổi khác nhau có thể cho ra **cùng một đồ thị trừu tượng** kết quả → dùng **hashing** để mỗi node (đồ thị tương đương) chỉ được khám phá **một lần**.
- Nhờ vậy cây tìm kiếm thực chất có cấu trúc **DAG (Directed Acyclic Graph)**.

### 5.6 Tabu List
- ARGA chạy đồng thời nhiều graph abstraction trên **cùng một cây tìm kiếm** → dễ bị kẹt ở lời giải cục bộ không hứa hẹn (do greedy best-first).
- Giải pháp: theo dõi hiệu năng của từng abstraction; nếu một abstraction liên tục cho kết quả tệ dần → tạm thời đưa vào **Tabu List**, không khám phá thêm node dùng abstraction đó trong một khoảng thời gian.

## 6. Thực nghiệm

### 6.1 Thiết lập
- Chọn **160 tác vụ object-centric** từ ARC, chia 3 nhóm:
  1. **Object Recoloring** (đổi màu đối tượng)
  2. **Object Movement** (di chuyển đối tượng)
  3. **Object Augmentation** (mở rộng/thêm mẫu vào đối tượng)
- So sánh với **lời giải hạng nhất Kaggle 2020** (top quarks), chạy không giới hạn thời gian thi đấu, lấy candidate điểm cao nhất.

### 6.2 Kết quả chính (Bảng 4)

| Model | Loại tác vụ | # Training Correct | # Testing Correct | Avg. Nodes | Avg. Time (s) |
|---|---|---|---|---|---|
| ARGA | movement | 18/31 (58.06%) | 17/31 (54.84%) | 3830.35 | 89.75 |
| ARGA | recolor | 25/62 (40.32%) | 23/62 (37.10%) | 12316.87 | 326.83 |
| ARGA | augmentation | 20/67 (29.85%) | 17/67 (25.37%) | 4668.82 | 67.09 |
| **ARGA** | **all** | **63/160 (39.38%)** | **57/160 (35.62%)** | **7504.81** | **178.66** |
| Kaggle 1st | movement | 21/31 (67.74%) | 15/31 (48.39%) | 2,176,777.67 | 62.45 |
| Kaggle 1st | recolor | 23/62 (37.10%) | 28/62 (45.16%) | 2,290,441.32 | 93.19 |
| Kaggle 1st | augmentation | 35/67 (52.24%) | 21/67 (31.34%) | 2,248,151.10 | 66.07 |
| **Kaggle 1st** | **all** | **79/160 (49.38%)** | **64/160 (40.00%)** | **2,249,924.92** | **77.08** |

**Nhận xét:**
- ARGA thua độ chính xác Kaggle winner ở hầu hết loại (trừ movement, ARGA vượt trội hơn về #Testing Correct: 54.84% vs 48.39%). Lý do khả dĩ: DSL của ARGA chưa đủ biểu đạt (chỉ phát triển dựa trên tập con 160 tác vụ), trong khi DSL Kaggle được xây từ việc giải tay 200 tác vụ.
- ARGA hiệu quả tìm kiếm vượt trội: **ít hơn ~3 bậc độ lớn (1000×)** số node cây tìm kiếm cần duyệt để đến lời giải.
- **Khoảng cách giữa #Training Correct và #Testing Correct nhỏ hơn nhiều ở ARGA** so với Kaggle (63→57, giảm 6 so với 79→64, giảm 15) → ARGA ít bị **overfitting** vào ví dụ training hơn, tức khái quát hóa tốt hơn.
- Lưu ý: ARGA cài bằng Python, Kaggle solution cài bằng C++ (nên so sánh thời gian tuyệt đối cần thận trọng — nhưng số node duyệt là so sánh công bằng về độ hiệu quả thuật toán).

### 6.3 Ablation Study (Bảng 5, trên toàn bộ 160 tác vụ)

| Model (biến thể) | # Training Correct | # Testing Correct | Avg. Nodes | Avg. Time (s) |
|---|---|---|---|---|
| **ARGA** (đầy đủ) | 63 (39.38%) | 57 (35.62%) | 7504.81 | 178.66 |
| **-CA** (bỏ constraint acquisition) | 62 (38.75%) | 55 (34.38%) | 12114.25 | 227.62 |
| **-SF** (dùng breadth-first thay vì search strategy đề xuất cho abstraction) | 60 (37.50%) | 54 (33.75%) | 8530.17 | 197.54 |
| **-TL** (bỏ Tabu List) | 64 (40.00%) | 57 (35.62%) | 7702.53 | 169.52 |
| **-H** (bỏ Hashing) | 62 (38.75%) | 57 (35.62%) | 26107.58 | 172.77 |

**Nhận xét:**
- **Constraint Acquisition (-CA)** rất hiệu quả: bỏ nó làm số node trung bình tăng, cụ thể trung bình giảm **38%** số node cần duyệt khi có CA (so với không có).
- **Hashing (-H)**: có tác động rất lớn đến hiệu quả tìm kiếm (số node tăng vọt từ 7504.81 lên 26107.58 khi bỏ hashing) dù không ảnh hưởng nhiều đến accuracy.
- **Tabu List** và **search strategy phù hợp** cũng đóng góp vào hiệu năng tốt nhất, dù ảnh hưởng đến accuracy không lớn bằng CA/Hashing.
- Bảng 11 (phụ lục) cho thấy **không có khác biệt đáng kể** về tập tác vụ được giải giữa các biến thể — các biến thể giải các tác vụ gần tương tự nhau.

## 7. Công trình liên quan (Related Work — tóm tắt)

- **Các ARC solver hiện có:** phần lớn solver thành công dùng **program synthesis** trong một DSL (Kaggle 2020). Con người có thể diễn đạt lời giải ARC bằng ngôn ngữ tự nhiên đủ biểu đạt (Johnson et al. 2021) → gợi ý ARC giải được nếu có DSL đủ mạnh + thuật toán synthesis hiệu quả, đúng như Chollet (2019) đề xuất ban đầu.
  - **Kaggle winner:** DSL xây bằng tay từ việc giải tác vụ thủ công; synthesis bằng tìm kiếm trên DAG (mỗi node = ảnh, cạnh = biến đổi).
  - **Hạng 2 Kaggle:** thêm bước tiền xử lý (preprocessing) trước khi áp dụng cách tiếp cận tương tự.
  - Nhiều top performer khác của Kaggle cũng theo hướng tương tự (Golubev, Liukis, Penrose).
  - Fischer et al. (2020): dùng **Grammatical Evolution**.
  - Alford et al. (2021): dùng **DreamCoder** để sinh abstraction từ DSL đơn giản qua nén (compression), rồi tổng hợp lời giải bằng neural-guided synthesis.
- **Các hướng khác (chưa đạt SOTA):**
  - **Neural Abstract Reasoner** (Kolev, Georgiev, Penkov 2020) — deep learning thuần túy.
  - Assouel et al. (2022) — **compositional imagination**, sinh tác vụ chưa thấy để khái quát hóa tốt hơn.
  - Ferré (2021) — dựa trên **descriptive grid models**.
- **Constraint Acquisition (CA)** là lĩnh vực sinh mô hình Constraint Programming từ ví dụ (De Raedt, Passerini, Teso 2018). Có 2 dạng:
  - **Active CA:** cần tương tác với người dùng (Bessiere et al. 2013; Arcangioli et al. 2016).
  - **Passive CA:** chỉ cần ví dụ ban đầu (Bessiere et al. 2005) — đây là hướng ARGA dùng, lấy cảm hứng từ **ModelSeeker** (tìm ràng buộc liên quan từ catalog ràng buộc toàn cục) và hệ thống của Lallouet et al. (2010) dùng **ILP**.

## 8. Kết luận

ARGA là một framework object-centric giải ARC bằng cách: (1) sinh các phép trừu tượng hóa đồ thị từ ảnh, (2) tìm kiếm có hướng dẫn bởi ràng buộc trên không gian đồ thị đó. Kết quả trên tập con object-centric của ARC cho thấy nhiều hứa hẹn: dù độ chính xác còn kém một chút so với đội vô địch Kaggle, hiệu quả tìm kiếm (số node cây cần duyệt) vượt trội rõ rệt — cho thấy tiềm năng lớn nếu tiếp tục phát triển DSL biểu đạt hơn.

## 9. Phụ lục kỹ thuật

### 9.1 Algorithm 1 — Non-background single-color connected pixels graph abstraction
```
Input: Grid Image I
Output: Abstracted Graph G

1. Xác định màu nền background-color
2. Xây dựng đồ thị lưới 2D I' cho ảnh I: mỗi pixel là 1 node, 
   cạnh nối các pixel liền kề
3. Khởi tạo đồ thị trừu tượng G rỗng
4. for color trong mọi màu không phải nền:
5.     Tìm subgraph SG của I' với node.Color == color
6.     Tìm các connected components C của SG
7.     for component trong C:
8.         Thêm node vào G
9.         G.pixels = component
10.        G.color = color
11.    end for
12. end for
13. Thêm cạnh giữa các node dựa trên ảnh I, gắn quan hệ vertical/horizontal
14. return G
```

### 9.2 Bảng 6 — Danh sách đầy đủ Object Relations
`containsNode`, `containsPixel`, `edgeSource`, `edgeTarget`, `direction`, `overlap`, `neighbor`, `color`, `size`, `Rel` (tổng quát). Có thể mở rộng thêm quan hệ mới, ví dụ `distance(Edge, Distance)` để biểu diễn khoảng cách giữa 2 node.

### 9.3 Bảng 7 — Base Filters đầy đủ
`filterByColor`, `filterBySize`, `filterByNeighborColor`, `filterByNeighborSize` (4 filter cơ sở).

### 9.4 Bảng 8 — Transformations đầy đủ
`updateColor`, `move`, `moveMax`, `rotate`, `fillRectangle`, `hollowRectangle`, `addBorder`, `insertPattern`, `mirror`, `extend`, `flip`, `transform` (tổng quát) — 11 transformation.

### 9.5 Bảng 9 — Hàm heuristic (bảng phạt pixel) — xem mục 5.2.

### 9.6 Bảng 10 — Ví dụ Constraints — xem mục 5.3.

### 9.7 Bảng 11 — Overlap giữa các biến thể (số tác vụ được cả 2 biến thể cùng giải được)

| | ARGA | -CA | -SF | -TL | -H |
|---|---|---|---|---|---|
| **ARGA** | 57 | 54 | 53 | 56 | 56 |
| **-CA** | 54 | 55 | 51 | 53 | 54 |
| **-SF** | 53 | 51 | 54 | 53 | 52 |
| **-TL** | 56 | 53 | 53 | 57 | 55 |
| **-H** | 56 | 54 | 52 | 55 | 57 |

(đường chéo = tổng số tác vụ giải được bởi chính biến thể đó; ô ngoài đường chéo = số tác vụ mà cả hai biến thể tương ứng cùng giải được)

## 10. Thuật ngữ nhanh (Glossary) cho agent

| Thuật ngữ | Giải thích ngắn |
|---|---|
| ARC | Abstraction and Reasoning Corpus — bộ benchmark suy luận trừu tượng của Chollet (2019) |
| ARGA | Abstract Reasoning with Graph Abstractions — hệ thống đề xuất trong bài báo |
| Graph abstraction | Phép ánh xạ ảnh lưới 2D → đồ thị đối tượng |
| DSL | Domain Specific Language — ngôn ngữ đặc thù định nghĩa filter, transformation, parameter binding |
| Filter | Vị từ logic bậc một dùng để chọn node thỏa điều kiện |
| Transformation | Phép biến đổi thay đổi thuộc tính/pixel của node đã lọc |
| Parameter binding (`Param`) | Hàm sinh tham số động cho transformation dựa trên ngữ cảnh node |
| Full Operation | Kết hợp (filter, transformation, parameter bindings) áp dụng cho mọi node thỏa filter |
| Constraint-guided search | Tìm kiếm cây có cắt tỉa dựa trên ràng buộc học được từ ví dụ training |
| Constraint Acquisition | Thuật toán tự động suy ra ràng buộc nào phải đúng, dựa trên so sánh input/output |
| Hashing | Kỹ thuật tránh khám phá lại các trạng thái đồ thị trùng lặp (biến cây tìm kiếm thành DAG) |
| Tabu List | Cơ chế tạm loại các graph abstraction đang cho kết quả tệ dần khỏi tìm kiếm |
| Heuristic (penalty score) | Điểm đánh giá độ gần giữa ảnh tái tạo từ node hiện tại và ảnh output mục tiêu |
