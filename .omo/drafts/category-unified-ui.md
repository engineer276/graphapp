---
slug: category-unified-ui
status: plan-written
intent: clear
review_required: false
pending-action: start-work
approach: Wire existing InputParameter through API + new CategoryParameterUI component
---

# Draft: category-unified-ui

## Components (topology ledger)
| id | outcome | status | evidence |
|----|---------|--------|----------|
| BuiltinAlgorithmRegistry | Add inputParameters to builtin entries | active | BuiltinAlgorithmRegistry.java:27-48 |
| AlgorithmController | Include inputParameters in /available response | active | AlgorithmController.java:207-259 |
| CategoryParameterUI | New component renders inputs from inputParameters array | active | New file |
| AlgorithmPanel | Replace hardcoded blocks with CategoryParameterUI | active | AlgorithmPanel.jsx:150-198 |
| handleRun | Build params dynamically from inputParameters | active | AlgorithmPanel.jsx:54-75 |

## Open assumptions (announced defaults)
| assumption | adopted default | rationale | reversible? |
|------------|----------------|-----------|-------------|
| Builtin inputParameters are auto-generated from category | Yes — each category maps to a fixed set | No contributor involvement needed for builtins | Yes — can add manual overrides later |
| inputParameters for builtins use same InputParameter model | Yes | Consistent with contributed algorithms | No |

## Findings (cited - path:lines)
- `InputParameter` model exists: `name`, `type`, `label`, `defaultValue` — `src/main/java/com/graphapp/model/InputParameter.java:16`
- `AlgorithmDefinition.inputParameters` JSON column exists — `AlgorithmDefinition.java:61-63`
- `AlgorithmDefinitionDTO` includes `inputParameters` — `AlgorithmDefinitionDTO.java:29`
- `AlgorithmSubmitRequest` includes `inputParameters` — `AlgorithmSubmitRequest.java:27`
- `BuiltinAlgorithmRegistry` does NOT include `inputParameters` — `BuiltinAlgorithmRegistry.java:51-63` (only slug/name/category/complexity/needsSource/needsTarget)
- `AlgorithmController.getAvailableAlgorithms()` infers needsSource/needsTarget from inputParameters but does NOT include inputParameters in response — `AlgorithmController.java:233-246`
- Frontend hardcoded blocks: source/target selectors (lines 150-184), graph-coloring m input (lines 186-198)
- `AlgorithmPanel.jsx` handleRun has hardcoded pagerank/graph-coloring param logic (lines 66-71)

## Decisions (with rationale)
1. **Switch on category, not slug** — eliminates per-algorithm switch, contributed algorithms auto-inherit correct UI
2. **OTHER category: contributor declares parameters** — AlgorithmDefinition.inputParameters already supports this
3. **5 basic types**: vertex, number, select, text, boolean — covers all graph algorithm inputs
4. **Keep needsSourceVertex/needsTargetVertex** — backward compat, used by compatibility hook

## Scope IN
- Backend: Add inputParameters to BuiltinAlgorithmRegistry entries (category-based auto-generation)
- Backend: Include inputParameters in /api/algorithms/available response for both builtins and contributed
- Frontend: New CategoryParameterUI component that renders from inputParameters array
- Frontend: Replace hardcoded source/target/mColors blocks with CategoryParameterUI
- Frontend: Update handleRun to build params dynamically from inputParameters values
- Backend tests: Verify /available response includes inputParameters

## Scope OUT (Must NOT have)
- No changes to InputParameter model (already has what we need)
- No changes to AlgorithmDefinition entity (already has inputParameters)
- No changes to AlgorithmDefinitionDTO or AlgorithmSubmitRequest
- No new database migrations
- No custom React component type in inputParameters (5 types only)
- No changes to contributed algorithm submission flow

## Open questions
None — all decisions resolved via grilling session.

## Approval gate
status: plan-written
<!-- Plan written, awaiting user to run start-work. -->
