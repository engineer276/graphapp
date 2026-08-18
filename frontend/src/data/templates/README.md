# Contributor Algorithm Templates

This directory holds the starter templates contributors pick from when they submit an algorithm. Every template, regardless of language, follows one I/O contract. Read this page before you write or adapt a template. You should not need to read the Java backend to produce a compliant algorithm.

The contract is authoritative in [ADR-002](../../../.omo/docs/adr-002-unified-algorithm-io-contract.md). If anything here disagrees with ADR-002, ADR-002 wins.

## Input format

Your program reads one JSON object from **stdin**:

```json
{
  "vertices": [{"id": "A", "label": "A"}, {"id": "B", "label": "B"}, {"id": "C", "label": "C"}],
  "edges": [{"from": "A", "to": "B", "weight": 1.5}, {"from": "B", "to": "C", "weight": 2.0}],
  "source": "A",
  "target": "C"
}
```

- `vertices` is an array of objects, each with `id` (string) and `label` (string). Read the vertex id via `v["id"]` or `v.id`, not by treating the element itself as a string.
- `edges` uses canonical keys **`from`** and **`to`** (not `source`/`target`). `weight` is a number, default `1.0` when absent.
- `source` and `target` are vertex id strings. They appear only when the request supplies them, so always read them with a default (`.get("source")` in Python, `optString` in Java, `value_or` in C++).
- `constraintData` is optional and is not sent by the backend. CSP templates read it with `.get("constraintData", {})` and fall back to sensible defaults.

## Output format (hybrid schema)

Print **one JSON object** to **stdout**. The schema is hybrid: a minimal submission is accepted, but richer output unlocks animation and richer display.

**Required fields:**

- `success` (bool): always required.
- Plus at least one of `path` (array of vertex id strings) or `edges` (array of `{from, to, weight}`), or a `result` payload whose shape depends on the category (see table below).

**Optional fields:**

- `totalWeight` (number): total weight of `path` or `edges`. Shown in the result panel.
- `steps` (array): step-by-step animation trace. See [Step format](#step-format-optional-but-recommended).
- `statistics` (object): any extra metrics you want surfaced (iterations, edge counts, etc.).
- `distances` (object): mapping of vertex id to distance from source, for shortest-path categories.

A submission of `{"success": true, "path": ["A", "B", "C"]}` is valid and will render. Adding `steps` and `totalWeight` makes the step-by-step playback work.

## Per-category output table

Pick the row that matches your algorithm's category. The `result` key is kept for array-shaped categories because the frontend reads `Array.isArray(result)`.

| Category | Output shape |
|---|---|
| `shortest_path` | `{success, path, totalWeight, distances?}` |
| `mst` | `{success, edges, totalWeight}` |
| `traversal` | `{success, path}` |
| `clique` | `{success, path}` (clique vertices as path) |
| `coloring` | `{success, result: [{vertex, color}]}` (keep `result` key for array-shaped categories; frontend reads `Array.isArray(result)`) |
| `community` | `{success, result: [{vertex, community}]}` (contributor community uses `community` key; the frontend cluster case reads `result[0]?.cluster` for C/C++ only) |
| `pagerank` / `centrality` | `{success, result: [{vertex, score, rank?}]}` (frontend reads `Array.isArray(result)` + `item.score`) |
| `cp_solver` | `{success, result: [{vertex, value}], steps?}` |
| `constrained_clustering` | `{success, result: [{vertex, value}], steps?}` |
| `clustering` | `{success, result: [{vertex, cluster}]}` |
| `other` | `{success, result: raw_output}` |

## Step format (optional but recommended)

If you emit `steps`, each entry is an object with this shape:

```json
{
  "type": "VISIT",
  "nodeId": "A",
  "fromNodeId": "A",
  "toNodeId": "B",
  "weight": 1.5,
  "data": {},
  "description": "Visiting node A"
}
```

All fields except `type` are optional and used only when the step type calls for them. Supported `type` values:

| Type | Use it for | Typical fields |
|---|---|---|
| `START` | Algorithm begins | `nodeId` (source) |
| `VISIT` | A vertex is visited | `nodeId`, `description` |
| `END` | Algorithm finishes | `nodeId` (target or last) |
| `ITERATION` | A loop iteration boundary | `data` (iteration counter, etc.) |
| `ADD_EDGE` | An edge is added to the result | `fromNodeId`, `toNodeId`, `weight` |
| `ASSIGN_COLOR` | A color is assigned to a vertex | `nodeId`, `data: {color}` |
| `ASSIGN_COMMUNITY` | A community is assigned to a vertex | `nodeId`, `data: {community}` |
| `BACKTRACK` | The algorithm backtracks | `nodeId`, `description` |

If you omit `steps`, the dispatcher synthesizes a minimal trace from `path` or `edges`, so the animation still plays. Emitting your own `steps` gives a much better playback.

## Examples

The 12 Python templates in [`python/`](./python/) are the canonical reference implementations. They conform to both the input and output contracts above. Read the one that matches your category before you write your own.

| Category | Canonical template |
|---|---|
| `shortest_path` | [`python/shortest_path.py`](./python/shortest_path.py) |
| `mst` | [`python/mst.py`](./python/mst.py) |
| `traversal` | [`python/traversal_bfs.py`](./python/traversal_bfs.py) |
| `clique` | [`python/clique.py`](./python/clique.py) |
| `coloring` | [`python/graph_coloring.py`](./python/graph_coloring.py) |
| `community` | [`python/community.py`](./python/community.py) |
| `pagerank` / `centrality` | [`python/centrality.py`](./python/centrality.py) |
| `cp_solver` | [`python/cp_solver.py`](./python/cp_solver.py) |
| `constrained_clustering` | [`python/constrained_clustering.py`](./python/constrained_clustering.py) |
| `clustering` | [`python/clustering.py`](./python/clustering.py) |
| `coloring` (CP variant) | [`python/graph_coloring_cp.py`](./python/graph_coloring_cp.py) |
| `other` | [`python/other.py`](./python/other.py) |

## Java/C++ gap note

The Java and C++ templates in this directory are **not yet updated** to the new input contract. They still expect vertices as bare strings (`["A", "B"]`), but the backend now sends objects (`[{"id": "A", "label": "A"}]`). If you submit a Java or C++ algorithm, adapt the vertex reading to match ADR-002 before you run it, or it will crash on `vertices[0]['id']`.

This gap is accepted risk per ADR-002. The Java/C++ templates will be rewritten when a contributor next submits or re-approves one of them, not as a bulk rewrite now.
