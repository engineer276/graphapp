# Louvain -> LabelPropagation rename (2026-08)

The community-detection service was renamed because it implements asynchronous
label propagation, not Louvain (no modularity optimization / no aggregation).

- Classes: `LabelPropagationCommunityService` / `LabelPropagationCommunityServiceImpl`
  in `src/main/java/com/graphapp/service/algorithm/`.
- Files were renamed to match the classes; a prior pass renamed only the class
  declarations, which broke the whole build (`class X is public, should be
  declared in a file named X.java`). That single error aborts annotation
  processing, so Lombok never runs and the log floods with bogus
  "cannot find symbol builder()/log" errors across unrelated files. If you ever
  see that flood, look for a filename/class mismatch first.
- `AlgorithmResult.algorithmName` is now `"Label Propagation Community Detection"`.
  Frontend gates on that exact string: `ResultsViewer.jsx` `isCommunitySteps`,
  `GraphViewer.jsx` `COMPLEXITY` map. Keep them in sync with the backend string.
- Public API unchanged on purpose: endpoint stays `/api/user/algorithms/louvain-community`,
  and the frontend route key / `pagerank.js` mapping key stay `'louvain-community'`.

## Build note (Windows)
`./mvnw` fails (`not a valid Win32 application`); use `cmd /c mvnw.cmd ... `.
