# decisions.md - category-unified-ui

## Decisions (from grilling session)
1. Switch on category, not slug - one shared UI per category.
2. OTHER category: contributor declares parameters via inputParameters.
3. 5 basic input types: vertex, number, select, text, boolean.
4. Keep needsSourceVertex/needsTargetVertex for backward compat; inputParameters purely for UI.
5. Backend auto-generates builtin inputParameters per category (no DB change).
