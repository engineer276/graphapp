# ADR-002: Unified Algorithm I/O Contract

**Date:** 2026-08-18
**Status:** Accepted (per algo-unification plan, todo 1)
**Relates to:** `.omo/notepads/algo-unification-role-fixes/`

## Context

Contributor algorithms run in a Docker sandbox (`CodeExecutionService`), receive a JSON graph on stdin, and print a JSON result on stdout. The dispatcher (`AlgorithmExecutionDispatcher`) parses stdout and maps it into `AlgorithmResult`. Today there is no written contract:

- `serializeGraph` emits vertices as `["A","B"]` (raw strings), but CSP templates expect `v['id']`. A contributor reading `vertices[0]['id']` crashes because `vertices[0]` is a string, not an object.
- Contributor stdout is set as a raw string in `.result()` (dispatcher line 218: `.result(exec.getStdout())`), while the frontend expects a JSON object/array. It reads `result.edges`, `result.mstEdges`, `Array.isArray(result)`, `result[0]?.cluster`, and `item.score` — all of which fail on a raw string.
- Each template emits a different output shape. There is no shared schema, so the dispatcher's parsing logic and the frontend's rendering logic are both guessing.

## Decision

### 1. Input contract

`serializeGraph` output (stdin to the sandbox):

```json
{
  "vertices": [{"id": "A", "label": "A"}, ...],
  "edges": [{"from": "A", "to": "B", "weight": 1.5}],
  "source": "A",
  "target": "C"
}
```

- `id` and `label` are strings.
- `weight` is a number (default 1.0 if absent).
- `source`/`target` are vertex IDs (strings), present only when the request supplies them.
- **Edge keys are canonical `from`/`to`** (not `source`/`target`). 9 of 12 Python templates already use this. The CSP templates (`cp_solver.py`, `graph_coloring_cp.py`) must be fixed to match.
- **`constraintData` is optional.** `serializeGraph` does NOT send it. CSP templates use `.get('constraintData', {})` with defaults (domain 1..vertexCount, constraint type 'all-diff'). No crash when absent.

This is a change from the current `serializeGraph` output: vertices go from bare strings `["A","B"]` to objects `[{"id":"A","label":"A"}]`.

### 2. Output contract (hybrid schema)

Contributor stdout must be valid JSON with:

- **Required:** `{success: bool}` plus at least one of `path: [string]` OR `edges: [{from, to, weight}]`.
- **Optional:** `totalWeight: number`, `steps: [{type, nodeId?, fromNodeId?, toNodeId?, weight?, data?, description?}]`, `statistics: {}`, `distances: {}`.

The schema is "hybrid": a minimal `{success, path}` submission is accepted, but contributors who emit `steps` and `totalWeight` get richer animation and display.

### 3. Dispatcher mapping

`executeContributed` (dispatcher lines 150-225):

- Parses stdout as JSON (already done at lines 175-183).
- Sets `.result(parsedJson)` — NOT the raw stdout string. This is the fix: today line 218 does `.result(exec.getStdout())`, which hands the frontend a string where it expects an object.
- Uses `steps` from the parsed JSON if present; else synthesizes steps from `path`/`edges` (already done at lines 208-213).
- Forwards `totalWeight` and `statistics` from the parsed JSON (new). Both fields exist on `AlgorithmResult` but `executeContributed` does not populate them today.
- `edges` lives INSIDE the parsed `result` object (nested), matching the frontend's `result.edges` / `result.mstEdges` access pattern (GraphViewer lines 243-246). Top-level `AlgorithmResult.path` stays a separate field.

### 4. Per-category output guidance

| Category | Output shape |
|---|---|
| `shortest_path` | `{success, path, totalWeight, distances?}` |
| `mst` | `{success, edges, totalWeight}` |
| `traversal` | `{success, path}` |
| `clique` | `{success, path}` (clique vertices as path) |
| `coloring` | `{success, result: [{vertex, color}]}` (keep `result` key for array-shaped categories; frontend reads `Array.isArray(result)` at GraphViewer:338) |
| `community` | `{success, result: [{vertex, community}]}` (contributor community uses `community` key; the frontend cluster case reads `result[0]?.cluster` at GraphViewer:342 for C/C++ only) |
| `pagerank` / `centrality` | `{success, result: [{vertex, score, rank?}]}` (frontend reads `Array.isArray(result)` + `item.score` at GraphViewer:308-318) |
| `cp_solver` | `{success, result: [{vertex, value}], steps?}` |
| `constrained_clustering` | `{success, result: [{vertex, value}], steps?}` |
| `clustering` | `{success, result: [{vertex, cluster}]}` |
| `other` | `{success, result: raw_output}` |

## Consequences

- **Python templates:** Rewritten as the canonical reference implementation. They conform to both the input and output contracts above.
- **Java/C++ templates (18 files): NOT rewritten this plan.** They will break with the new `serializeGraph` output (vertices as objects instead of bare strings). This gap is documented here as accepted risk.
- **R2 migration trigger:** When a Java/C++ contributor algorithm is next submitted or re-approved, rewrite the template to match the new input contract at that time. This avoids a bulk rewrite of 18 files for templates that may have no active contributors.
- **Existing approved Java/C++ contributor algorithms in the DB will break** when `serializeGraph` changes. This is an R2 risk, noted here. A migration script to re-validate or retire these rows is out of scope for this plan.
- **Frontend:** No change required. The frontend already reads `result.edges`, `result.mstEdges`, `Array.isArray(result)`, and `item.score` from a parsed object. The dispatcher fix (`.result(parsedJson)` instead of raw string) makes the frontend's existing code work as intended.

## Alternatives considered

**(a) Rich schema requiring `steps` from all contributors.** Rejected. A high bar that breaks low-effort submissions. A contributor who prints `{"success": true, "path": ["A","B","C"]}` should not be rejected for missing `steps`. The hybrid schema rewards rich output without mandating it.

**(b) Minimal schema with only `path`/`edges`.** Rejected. No reward for rich output means animation stays primitive. Contributors have no reason to emit `steps`, `totalWeight`, or `statistics`, and the frontend's step-by-step playback never activates for contributed algorithms.

**(c) Dual input format (string OR object vertices).** Rejected. Two code paths in every template, ambiguous parsing, and the dispatcher cannot know which format a contributor expects. One canonical format is simpler and safer.
