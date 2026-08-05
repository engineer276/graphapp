# Huong dan dien Form Thuat toan

Huong dan day du cach dien form tao moi thuat toan trong he thong Graph Algorithm System.

---

## Muc luc

1. [Form Submit Thuat toan moi](#1-form-submit-thuat-toan-moi)
2. [Thuat toan mau Java (Built-in style)](#2-thuat-toan-mau-java-built-in-style)
3. [Thuat toan mau Python (Contributed style)](#3-thuat-toan-mau-python-contributed-style)
4. [Test Cases mau](#4-test-cases-mau)
5. [API Endpoints tham khao](#5-api-endpoints-tham-khao)
6. [Quy tac + Template nhanh](#6-quy-tac--template-nhanh)
7. [Nut "Load Example" + contract stdin/stdout](#7-nut-load-example--contract-stdinstdout)

---

## 1. Form Submit Thuat toan moi

Thuc day request body gui den `POST /api/contributor/algorithms`. Moi truong duoi day ung voi `AlgorithmSubmitRequest.java`.

### Cac truong chinh

| Truong | Kieu | Bat buoc | Mo ta |
|--------|------|----------|-------|
| `name` | String | Co | Ten thuat toan. Khong trung voi ten built-in (dijkstra, kruskal, pagerank, ...). |
| `description` | String | Co | Mo ta ngan gon cach thuat toan hoat dong. |
| `category` | String | Co | Nhom: `shortest-path`, `mst`, `clique`, `pagerank`, `coloring`, `community`, `other`. |
| `timeComplexity` | String | Khong | Do phuc tap thoi gian, vi du: `O((V + E) log V)`. |
| `spaceComplexity` | String | Khong | Do phuc tap khong gian, vi du: `O(V)`. |
| `supportedGraphTypes` | List\<String\> | Co | Loai do thi ho tro: `DIRECTED`, `UNDIRECTED`, hoac ca hai `DIRECTED, UNDIRECTED`. |
| `language` | Language enum | Co | `JAVA`, `PYTHON`, hoac `CPP`. |
| `processingLogic` | String | Khong | Mo ta buoc xu ly (pseudocode hoac giai thuat). |
| `inputParameters` | List\<InputParameter\> | Khong | Danh sach tham so dau vao. |
| `testCases` | List\<TestCase\> | Khong | Danh sach test case de kiem tra. |
| `visualizationConfig` | Map\<String, Object\> | Khong | Cau hinh hien thi (mau sac, kich thuoc, ...). |

### Cau truc InputParameter

`InputParameter.java` co 4 truong:

| Truong | Kieu | Mo ta | Vi du |
|--------|------|-------|-------|
| `name` | String | Ten tham so (camelCase) | `sourceVertex` |
| `type` | String | Kieu du lieu: `String`, `Integer`, `Double`, `Boolean`, `List`, `Map` | `String` |
| `label` | String | Nhan hien thi tren form | `Source Vertex` |
| `defaultValue` | String | Gia tri mac dinh (co the null) | `A` |

### Cau truc TestCase

`TestCase.java` co 2 truong:

| Truong | Kieu | Mo ta |
|--------|------|-------|
| `input` | String | JSON string dau vao |
| `expectedOutput` | String | JSON string dau ra mong muon |

### Ví du JSON day du

```json
{
  "name": "Bellman-Karp",
  "description": "Shortest path using Bellman-Karp with queue optimization",
  "category": "shortest-path",
  "timeComplexity": "O(V * E)",
  "spaceComplexity": "O(V)",
  "supportedGraphTypes": ["DIRECTED", "UNDIRECTED"],
  "language": "JAVA",
  "processingLogic": "Initialize dist[source] = 0, others = infinity. Process edges V-1 times.",
  "inputParameters": [
    {
      "name": "sourceVertex",
      "type": "String",
      "label": "Source Vertex",
      "defaultValue": "A"
    },
    {
      "name": "targetVertex",
      "type": "String",
      "label": "Target Vertex",
      "defaultValue": "E"
    }
  ],
  "testCases": [
    {
      "input": "{\"vertices\":[\"A\",\"B\",\"C\",\"D\",\"E\"],\"edges\":[{\"from\":\"A\",\"to\":\"B\",\"weight\":1},{\"from\":\"B\",\"to\":\"C\",\"weight\":2},{\"from\":\"C\",\"to\":\"E\",\"weight\":3}]}",
      "expectedOutput": "{\"path\":[\"A\",\"B\",\"C\",\"E\"],\"totalWeight\":6}"
    }
  ],
  "visualizationConfig": {
    "color": "#007aff",
    "highlightPath": true
  }
}
```

---

## 2. Thuat toan mau Java (Built-in style)

Thuat toan built-in duoc viet truc tiep trong package `com.graphapp.service.algorithm`. Mo dich vu ke thua tu `GraphRepository` va `JGraphTConverter`.

### Mau 2.1: Shortest Path Service

**File:** `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java`

**Pattern chung:**
1. Load Graph tu DB bang `graphRepository.findById(graphId)`
2. Convert sang JGraphT bang `converter.toJGraphT(graph)`
3. Chay thuat toan JGraphT
4. Xay dung `AlgorithmResult` voi ket qua

```java
package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.GraphPath;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShortestPathService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    public AlgorithmResult dijkstra(Long graphId, String source, String target) {
        try {
            // 1. Load graph tu DB
            Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

            // 2. Convert sang JGraphT
            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            // 3. Chay thuat toan
            long startTime = System.currentTimeMillis();
            DijkstraShortestPath<String, DefaultWeightedEdge> algorithm =
                    new DijkstraShortestPath<>(jgraph);
            GraphPath<String, DefaultWeightedEdge> path =
                    algorithm.getPath(source, target);
            long executionTime = System.currentTimeMillis() - startTime;

            // 4. Kiem tra ket qua
            if (path == null) {
                return AlgorithmResult.builder()
                        .algorithmName("Dijkstra")
                        .success(false)
                        .errorMessage("No path exists between " + source + " and " + target)
                        .source("BUILTIN")
                        .build();
            }

            // 5. Xay dung ket qua
            return AlgorithmResult.builder()
                    .algorithmName("Dijkstra")
                    .executionTimeMs(executionTime)
                    .path(path.getVertexList())
                    .totalWeight(path.getWeight())
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Dijkstra", e);
            return AlgorithmResult.builder()
                    .algorithmName("Dijkstra")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }
}
```

**Cac thuoc tinh AlgorithmResult quan trong:**

| Thuoc tinh | Kieu | Mo ta |
|------------|------|-------|
| `algorithmName` | String | Ten thuat toan |
| `executionTimeMs` | Long | Thoi gian chay (ms) |
| `path` | List\<String\> | Duong di (neu co) |
| `totalWeight` | Double | Tong trong so duong di |
| `success` | boolean | Thanh hay that bai |
| `errorMessage` | String | Loi (neu that bai) |
| `source` | String | `"BUILTIN"` cho thuat toan noi bo |
| `steps` | List\<AlgorithmStep\> | Cac buoc thuc thi (auto-build tu path) |
| `complexity` | String | Do phuc tap |
| `statistics` | Map\<String, Object\> | Thong ke bo sung |

### Mau 2.2: Minimum Spanning Tree Service

**File:** `src/main/java/com/graphapp/service/algorithm/MSTService.java`

```java
package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.alg.spanning.KruskalMinimumSpanningTree;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MSTService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    public AlgorithmResult kruskal(Long graphId) {
        try {
            Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            if (jgraph.vertexSet().isEmpty()) {
                return AlgorithmResult.builder()
                        .algorithmName("Kruskal")
                        .success(false)
                        .errorMessage("Graph is empty")
                        .source("BUILTIN")
                        .build();
            }

            long startTime = System.currentTimeMillis();

            KruskalMinimumSpanningTree<String, DefaultWeightedEdge> algorithm =
                    new KruskalMinimumSpanningTree<>(jgraph);

            Set<DefaultWeightedEdge> mstEdges = algorithm.getSpanningTree().getEdges();
            double totalWeight = algorithm.getSpanningTree().getWeight();

            long executionTime = System.currentTimeMillis() - startTime;

            // Kiem tra do thi co lien thong khong
            if (mstEdges.size() != jgraph.vertexSet().size() - 1) {
                return AlgorithmResult.builder()
                        .algorithmName("Kruskal")
                        .success(false)
                        .errorMessage("Graph is not connected, MST does not exist")
                        .source("BUILTIN")
                        .build();
            }

            // Chuyen doi canh thanh danh sach string
            List<String> edgeList = mstEdges.stream()
                    .map(edge -> String.format("%s-%s (%.2f)",
                            jgraph.getEdgeSource(edge),
                            jgraph.getEdgeTarget(edge),
                            jgraph.getEdgeWeight(edge)))
                    .collect(Collectors.toList());

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("vertices", jgraph.vertexSet().size());
            statistics.put("edgesInMST", mstEdges.size());
            statistics.put("originalEdges", jgraph.edgeSet().size());
            statistics.put("totalWeight", totalWeight);

            return AlgorithmResult.builder()
                    .algorithmName("Kruskal")
                    .executionTimeMs(executionTime)
                    .result(edgeList)
                    .totalWeight(totalWeight)
                    .statistics(statistics)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing Kruskal", e);
            return AlgorithmResult.builder()
                    .algorithmName("Kruskal")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }
}
```

**Luu y khi viet built-in service:**

- Luon su dung `@RequiredArgsConstructor` de inject dependency
- Luon wrap trong try-catch va tra ve `AlgorithmResult` voi `success=false` khi co loi
- `source` phai la `"BUILTIN"`
- Thoi gian chay tinh tu `System.currentTimeMillis()`
- Kiem tra graph rong truoc khi chay thuat toan

---

## 3. Thuat toan mau Python (Contributed style)

Thuat toan contributed duoc viet bang Python, doc input tu stdin, in output ra stdout. He thong se serialize do thi thanh JSON va truyen vao stdin.

### Dang du lieu dau vao (stdin JSON)

He thong truyen vao JSON voi cau truc:

```json
{
  "vertices": ["A", "B", "C", "D", "E"],
  "edges": [
    {"from": "A", "to": "B", "weight": 1.0},
    {"from": "B", "to": "C", "weight": 2.0},
    {"from": "C", "to": "D", "weight": 3.0},
    {"from": "D", "to": "E", "weight": 4.0}
  ]
}
```

### Mau 3.1: Graph Coloring (Greedy)

```python
import sys
import json

def greedy_graph_coloring(vertices, edges):
    """Greedy coloring: moi dinh mau thap nhat chua duoc su dung bo ke."""
    # Xay dung adjacency list
    adj = {v: set() for v in vertices}
    for edge in edges:
        adj[edge["from"]].add(edge["to"])
        adj[edge["to"]].add(edge["from"])

    # Greedy coloring
    colors = {}
    for v in vertices:
        used_colors = set()
        for neighbor in adj[v]:
            if neighbor in colors:
                used_colors.add(colors[neighbor])

        # Chon mau thap nhat chua su dung
        color = 0
        while color in used_colors:
            color += 1
        colors[v] = color

    return colors

def main():
    # Doc input tu stdin
    input_data = json.loads(sys.stdin.read())

    vertices = input_data["vertices"]
    edges = input_data["edges"]

    # Chay thuat toan
    colors = greedy_graph_coloring(vertices, edges)

    # Dem so mau su dung
    num_colors = len(set(colors.values())) if colors else 0

    # In ket qua ra stdout
    result = {
        "colors": colors,
        "numColors": num_colors
    }
    print(json.dumps(result))

if __name__ == "__main__":
    main()
```

**Dang output (stdout JSON):**

```json
{
  "colors": {"A": 0, "B": 1, "C": 0, "D": 1},
  "numColors": 2
}
```

### Mau 3.2: Community Detection (Label Propagation)

```python
import sys
import json
import random

def label_propagation(vertices, edges, max_iterations=10):
    """Label propagation don gian cho community detection."""
    # Xay dung adjacency list
    adj = {v: set() for v in vertices}
    for edge in edges:
        adj[edge["from"]].add(edge["to"])
        adj[edge["to"]].add(edge["from"])

    # Khoi tao: moi dinh la mot community
    labels = {v: v for v in vertices}

    # Lap lai
    for _ in range(max_iterations):
        changed = False
        random.shuffle(list(vertices))

        for v in vertices:
            if not adj[v]:
                continue
            # Dem label cua ke lang giem
            label_count = {}
            for neighbor in adj[v]:
                lbl = labels[neighbor]
                label_count[lbl] = label_count.get(lbl, 0) + 1

            if label_count:
                # Chon label pho bien nhat
                max_count = max(label_count.values())
                candidates = [l for l, c in label_count.items() if c == max_count]
                new_label = random.choice(candidates)

                if labels[v] != new_label:
                    labels[v] = new_label
                    changed = True

        if not changed:
            break

    # Nhom dinh theo community
    communities = {}
    for v, label in labels.items():
        if label not in communities:
            communities[label] = []
        communities[label].append(v)

    return labels, communities

def main():
    input_data = json.loads(sys.stdin.read())

    vertices = input_data["vertices"]
    edges = input_data["edges"]

    labels, communities = label_propagation(vertices, edges)

    result = {
        "labels": labels,
        "communities": communities,
        "numCommunities": len(communities)
    }
    print(json.dumps(result))

if __name__ == "__main__":
    main()
```

---

## 4. Test Cases Mau

### Test Case 1: Shortest Path (Dijkstra)

**Input:**

```json
{
  "vertices": ["A", "B", "C", "D", "E"],
  "edges": [
    {"from": "A", "to": "B", "weight": 1},
    {"from": "A", "to": "C", "weight": 4},
    {"from": "B", "to": "C", "weight": 2},
    {"from": "B", "to": "D", "weight": 5},
    {"from": "C", "to": "D", "weight": 1},
    {"from": "C", "to": "E", "weight": 3},
    {"from": "D", "to": "E", "weight": 2}
  ]
}
```

**Expected Output (A den E):**

```json
{
  "path": ["A", "B", "C", "D", "E"],
  "totalWeight": 6.0
}
```

**Giai thich:** Duong di A -> B (1) -> C (2) -> D (1) -> E (2) = 6.

### Test Case 2: MST (Kruskal)

**Input:**

```json
{
  "vertices": ["A", "B", "C", "D"],
  "edges": [
    {"from": "A", "to": "B", "weight": 1},
    {"from": "A", "to": "C", "weight": 3},
    {"from": "B", "to": "C", "weight": 2},
    {"from": "B", "to": "D", "weight": 4},
    {"from": "C", "to": "D", "weight": 5}
  ]
}
```

**Expected Output:**

```json
{
  "edgesInMST": [
    "A-B (1.00)",
    "B-C (2.00)",
    "B-D (4.00)"
  ],
  "totalWeight": 7.0
}
```

**Giai thich:** MST chon 3 canh nho nhat: A-B (1), B-C (2), B-D (4). Tong trong so = 7.

### Test Case 3: Graph Coloring (Python contributed)

**Input:**

```json
{
  "vertices": ["A", "B", "C", "D"],
  "edges": [
    {"from": "A", "to": "B", "weight": 1},
    {"from": "A", "to": "C", "weight": 1},
    {"from": "B", "to": "C", "weight": 1},
    {"from": "C", "to": "D", "weight": 1}
  ]
}
```

**Expected Output:**

```json
{
  "colors": {"A": 0, "B": 1, "C": 2, "D": 0},
  "numColors": 3
}
```

**Giai thich:** A, B, C tao thanh clique size 3, can 3 mau. D chi ke voi C nen dung lai mau 0.

---

## 5. API Endpoints tham khao

### Contributed Algorithms (Contributor role)

| Method | Endpoint | Mo ta | Request Body |
|--------|----------|-------|--------------|
| POST | `/api/contributor/algorithms` | Submit thuat toan moi | `AlgorithmSubmitRequest` |
| POST | `/api/contributor/algorithms/draft` | Luu nhap | `AlgorithmSubmitRequest` |
| GET | `/api/contributor/algorithms` | Danh sach thuat toan cua toi | - |
| GET | `/api/contributor/algorithms/{id}` | Chi tiet thuat toan | - |
| PUT | `/api/contributor/algorithms/{id}` | Cap nhat thuat toan | `AlgorithmSubmitRequest` |
| DELETE | `/api/contributor/algorithms/{id}` | Xoa thuat toan | - |
| POST | `/api/contributor/algorithms/{id}/run-tests` | Chay test cases | `{testCases, sourceCode, language}` |

### User Algorithms (User role)

| Method | Endpoint | Mo ta | Request Body |
|--------|----------|-------|--------------|
| GET | `/api/user/algorithms/available` | Danh sach thuat toan (built-in + approved) | - |
| POST | `/api/user/algorithms/execute` | Chay thuat toan bat ky | `AlgorithmExecuteRequest` |
| POST | `/api/user/algorithms/shortest-path/dijkstra` | Dijkstra | `AlgorithmRequest` |
| POST | `/api/user/algorithms/shortest-path/bellman-ford` | Bellman-Ford | `AlgorithmRequest` |
| POST | `/api/user/algorithms/shortest-path/astar` | A* | `AlgorithmRequest` |
| POST | `/api/user/algorithms/shortest-path/compare` | So sanh shortest path | `AlgorithmRequest` |
| POST | `/api/user/algorithms/mst/kruskal` | Kruskal | `AlgorithmRequest` |
| POST | `/api/user/algorithms/mst/prim` | Prim | `AlgorithmRequest` |
| POST | `/api/user/algorithms/mst/compare` | So sanh MST | `AlgorithmRequest` |
| POST | `/api/user/algorithms/clique/max` | Max Clique | `AlgorithmRequest` |
| POST | `/api/user/algorithms/clique/all-maximal` | All Maximal Cliques | `AlgorithmRequest` |
| POST | `/api/user/algorithms/pagerank` | PageRank | `AlgorithmRequest` |
| POST | `/api/user/algorithms/pagerank/top` | Top Important Vertices | `AlgorithmRequest` |
| POST | `/api/user/algorithms/graph-coloring` | Graph Coloring | `AlgorithmRequest` |
| POST | `/api/user/algorithms/louvain-community` | Louvain Community | `AlgorithmRequest` |

### Cau truc Request

**AlgorithmRequest (cho built-in):**

```json
{
  "graphId": 1,
  "sourceVertex": "A",
  "targetVertex": "E",
  "parameters": {
    "dampingFactor": 0.85,
    "maxIterations": 100
  }
}
```

**AlgorithmExecuteRequest (cho contributed):**

```json
{
  "algorithmId": 5,
  "graphId": 1,
  "sourceVertex": "A",
  "targetVertex": "E",
  "parameters": {}
}
```

### Lifecycle cua Contributed Algorithm

1. **DRAFT:** Contributor luu nhap (`POST .../draft`)
2. **PENDING_REVIEW:** Contributor submit (`POST .../algorithms`)
3. **APPROVED:** Admin duyet, thuat toan xuat hien trong danh sach available
4. **REJECTED:** Admin tu choi, contributor co the sua lai va submit lai

---

## 6. Quy tac + Template nhanh

### Quy tac dat ten

- **Name:** Khong trung voi built-in algorithm (dijkstra, kruskal, pagerank, bellman-ford, astar, maxclique, graphcoloring, louvain)
- **Naming:** camelCase cho inputParameters, PascalCase cho class names
- **Category:** chi dung cac gia tri: `shortest-path`, `mst`, `clique`, `pagerank`, `coloring`, `community`, `other`
- **Language:** chi dung `JAVA`, `PYTHON`, `CPP`

### Debugging Tips

| Loi | Nguyen nhan | Cach sua |
|-----|-------------|----------|
| `Graph not found` | graphId khong ton tai | Kiem tra graph da duoc tao truoc khi submit |
| `No path exists` | 2 dinh khong co duong di | Kiem tra do thi lien thong |
| `Graph is not connected` | MST khong ton tai | Dam bao do thi lien thong cho MST |
| `Algorithm not found` | algorithmId sai | Kiem tra ID trong danh sach available |
| `Source code execution failed` | Python code co loi syntax | Chay thu code truoc khi submit |
| `Timeout` | Thuat toan qua cham | Don gian hoa thuat toan, giam kich thuoc do thi |

### Template Java (Built-in Service)

```java
package com.graphapp.service.algorithm;

import com.graphapp.dto.AlgorithmResult;
import com.graphapp.model.Graph;
import com.graphapp.repository.GraphRepository;
import com.graphapp.util.JGraphTConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MyAlgorithmService {

    private final GraphRepository graphRepository;
    private final JGraphTConverter converter;

    public AlgorithmResult execute(Long graphId) {
        try {
            Graph graph = graphRepository.findById(graphId)
                    .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

            org.jgrapht.Graph<String, DefaultWeightedEdge> jgraph =
                    converter.toJGraphT(graph);

            long startTime = System.currentTimeMillis();

            // TODO: Viet logic thuat toan tai day

            long executionTime = System.currentTimeMillis() - startTime;

            return AlgorithmResult.builder()
                    .algorithmName("MyAlgorithm")
                    .executionTimeMs(executionTime)
                    .success(true)
                    .source("BUILTIN")
                    .build();

        } catch (Exception e) {
            log.error("Error executing MyAlgorithm", e);
            return AlgorithmResult.builder()
                    .algorithmName("MyAlgorithm")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .source("BUILTIN")
                    .build();
        }
    }
}
```

### Template Python (Contributed Algorithm)

```python
import sys
import json

def solve(vertices, edges):
    """Thuc hien thuat toan. Tra ve dict ket qua."""
    # TODO: Viet logic thuat toan tai day
    result = {}
    return result

def main():
    # Doc input tu stdin
    input_data = json.loads(sys.stdin.read())

    vertices = input_data["vertices"]
    edges = input_data["edges"]

    # Chay thuat toan
    result = solve(vertices, edges)

    # In ket qua ra stdout
    print(json.dumps(result))

if __name__ == "__main__":
    main()
```

### Checklist truoc khi Submit

- [ ] Ten thuat toan khong trung voi built-in
- [ ] Category dung format (`shortest-path`, `mst`, `clique`, `pagerank`, `coloring`, `community`, `other`)
- [ ] Language dung enum (`JAVA`, `PYTHON`, `CPP`)
- [ ] InputParameters co ten camelCase, type dung
- [ ] TestCases co input va expectedOutput la JSON string
- [ ] Source code (neu Python) chay duoc voi input format dung
- [ ] Test cases pass khi dung endpoint `run-tests`

---

## Phu luc: Cac thuoc tinh Visualization Config

`visualizationConfig` la `Map<String, Object>` tuy y, nhung cac thong thuong su dung:

| Key | Kieu | Mo ta | Vi du |
|-----|------|-------|-------|
| `color` | String | Mau sac hien thi | `"#007aff"` |
| `highlightPath` | Boolean | Nhan bo duong di | `true` |
| `edgeLabel` | String | Nhan tren canh | `"weight"` |
| `nodeSize` | Integer | Kich thuoc dinh | `30` |

Cac gia tri nay duoc su dung boi frontend de hien thi, khong anh huong den logic thuat toan.

---

## 7. Nut "Load Example" + contract stdin/stdout

Trong **AlgorithmEditor.jsx** (page tao/sua thuoc tinh cua Contributor), co nut **"Load Example"**
canh dropdown chon ngon ngu. Nut nay tu dien san **source code mau** va **1 test case mau** theo
`category` + `language` dang chon, de Contributor chi can bam **Run test** cho pass ngay, khong phai
go code tay.

### Noi dung example lay tu dau

| Thanh phan | Vi tri |
|------------|--------|
| 27 file template (9 category x 3 language) | `frontend/src/data/templates/{python,java,cpp}/*.{py,java,cpp}` |
| Map category -> key template + testcase mau | `frontend/src/data/algorithmTemplates.js` (`TEMPLATES`, `EXAMPLE_TEST_CASES`, `CATEGORY_TEMPLATE_KEY`) |

- Key category: `shortestPath`, `mst`, `traversal`, `centrality`, `clique`, `graphColoring`,
  `community`, `clustering`, `other`.
- File template duoc import static qua Vite `?raw` nen di kem bundle build; khong can fetch runtime.

### Contract stdin/stdout (quan trong de template pass)

Moi template doc **1 doi tuong graph JSON** tu stdin va in **exactly 1 dong JSON** ra stdout:

```
stdin:  {"vertices":["A","B","C"],"edges":[{"from":"A","to":"B","weight":1},...],"source":"A"?,"target":"C"?}
stdout: {"..."}   <- 1 dong duy nhat, parse duoc bang JSON lib/parser cua ngon ngu do
```

- **Khong duoc in gi khac** (status, log, debug) ra stdout — se lam hong parse.
- **Weight nguyen phai in KHONG co hau to `.0`** (vi du `3` chu khong `3.0`). Backend so sanh
  ket qua bang Jackson `JsonNode.equals`, nen `3.0` va `3` bi coi la khac nhau -> test fail.
- Sanbox image (python:3.11-slim / temurin:21-jdk-alpine / gcc:13) **khong co** thu vien JSON cho
  Java/C++, nen template Java/Cpp tu phan tach + tu in JSON; rieng Python co san `json`.

### Test case mau (smoke) cho shortest_path

`EXAMPLE_TEST_CASES` khóa theo category, vi du `shortest_path`:

```
input:  {"vertices":["A","B","C"],"edges":[{"from":"A","to":"B","weight":1},{"from":"B","to":"C","weight":2}],"source":"A","target":"C"}
output: {"distances":{"A":0,"B":1,"C":3},"path":["A","B","C"],"source":"A","target":"C","totalWeight":3}
```

Test case mau dung **weight int** de khôi phuc loi hien thi ve `float/.0` neu template in sai.
