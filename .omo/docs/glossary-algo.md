# Glossary: Algorithm Domain (graphapp)

Terms specific to the graphapp algorithm execution and contribution system.

## Contributor algorithm

An algorithm submitted by a Contributor-role user, stored as source code in the `AlgorithmDefinition` table, and executed in a Docker sandbox via `CodeExecutionService`. Unlike built-in algorithms, contributor code is not compiled into the Spring Boot application. It runs as an isolated process that reads a JSON graph on stdin and prints a JSON result on stdout.

## Built-in algorithm

An algorithm implemented as a Java service inside the Spring Boot backend (e.g. `ShortestPathService`, `MSTService`, `GraphColoringService`), invoked directly by `AlgorithmExecutionDispatcher.executeBuiltin`. Built-in algorithms use JGraphT internally and populate `AlgorithmResult` in-process, with no sandbox or stdin/stdout contract.

## AlgorithmResult

The DTO (`com.graphapp.dto.AlgorithmResult`) that the dispatcher returns to the controller and frontend. It carries `success`, `result` (the parsed JSON object or built-in output), `path`, `totalWeight`, `steps`, `statistics`, `visualizationType`, and metadata. The frontend reads `result.edges`, `result.mstEdges`, `Array.isArray(result)`, and `item.score` from this object.

## AlgorithmStep

A single playback frame (`com.graphapp.dto.AlgorithmStep`) with fields `type`, `nodeId`, `fromNodeId`, `toNodeId`, `weight`, `data`, and `description`. The dispatcher synthesizes steps from `path` (START/VISIT/END) or `edges` (ADD_EDGE) when the contributor does not emit them. The frontend's step-by-step animation consumes these.

## VisualizationType

An enum (`com.graphapp.model.VisualizationType`) with six values: `TRAVERSAL_TRAIL`, `FINAL_PATH`, `FINAL_SUBGRAPH`, `VALUE_HEATMAP`, `COLORING_ASSIGNMENT`, `COMMUNITY_CLUSTER`. The frontend maps each to a display "kind" via `VISUALIZATION_KIND_MAP` (steps, path, subgraph, heatmap, coloring, cluster), which drives how `GraphViewer` derives highlight sets.

## serializeGraph

The method in `AlgorithmExecutionDispatcher` (lines 295-329) that converts a domain `Graph` into the JSON input contract sent to contributor sandboxes on stdin. Today it emits vertices as bare strings `["A","B"]` and edges as `{from, to, weight}` objects. ADR-002 changes vertices to `{id, label}` objects.

## executeContributed

The method in `AlgorithmExecutionDispatcher` (lines 150-225) that runs a contributor algorithm. It serializes the graph, calls `CodeExecutionService.execute`, parses stdout JSON, and builds an `AlgorithmResult`. The key fix in ADR-002 is setting `.result(parsedJson)` instead of the raw stdout string, so the frontend receives an object it can traverse.

## Hybrid schema

The output contract defined in ADR-002. A minimal `{success, path}` or `{success, edges}` submission is accepted, while optional `steps`, `totalWeight`, `statistics`, and `distances` enrich the frontend display. "Hybrid" means the schema has a required floor and an optional ceiling. Contributors get richer visualization for richer output, but low-effort submissions still work.

## Category

A classification of an algorithm by the shape of its output and the visualization it drives. ADR-002 defines 11 categories: `shortest_path`, `mst`, `traversal`, `clique`, `coloring`, `community`, `pagerank`/`centrality`, `cp_solver`, `constrained_clustering`, `clustering`, and `other`. Each category has an expected output shape in the per-category guidance table.

## Sandbox

An isolated Docker container (`graph-sandbox-java`, `graph-sandbox-python`, `graph-sandbox-cpp`) spawned by `CodeExecutionService` to execute user-submitted algorithm code. The sandbox enforces a timeout (`app.sandbox.timeout-seconds=30`) and memory limit (`app.sandbox.memory-limit=256m`). The backend communicates with the sandbox via stdin (JSON graph) and stdout (JSON result), with no network access.
