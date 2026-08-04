
## [2026-08-04 09:03:38] Task: frontend-null-category

Change: rontend/src/components/AlgorithmPanel.jsx line 40: const cat = algo.category; -> const cat = algo.category || 'OTHER';
Rationale: contributed algorithms with category === null grouped under a broken "null" key; fallback to 'OTHER' (label "Other" exists in CATEGORY_LABELS).

Verification:
- RED (pre-edit, verbatim old logic): input [{category:null,...},{category:'MST',...}] -> keys ["null","MST"]
- GREEN (post-edit, verbatim new logic): keys ["OTHER","MST"] (no 
ull key)
- 
pm run lint (frontend/): exit 0, zero warnings (eslint --max-warnings 0)
- 
pm run build (frontend/): exit 0, vite build ok (5.43s)
## [2026-08-04T09:06+07:00] Task: backend-try-catch
- Changed: AlgorithmController.getAvailableAlgorithms() — moved try/catch INSIDE the contributed-algorithms loop; one malformed entity (e.g. bad JSON column deserialized by Hibernate) no longer drops the whole list. Inner catch logs per-def: 'Skipping contributed algorithm {name} (id={id}): {msg}'. Outer catch message updated to 'Could not fetch contributed algorithms list from DB: {}'. Item-building logic byte-identical.
- Test: NEW AlgorithmControllerTest.brokenContributedAlgorithmDoesNotHideHealthyOnes (Mockito, no DB) — broken def (getSource() throws RuntimeException('malformed JSON')) + healthy def; asserts body contains exactly the healthy algorithm.
- Results: PRE-FIX RED — 'expected: <1> but was: <0>' with WARN 'returning built-ins only: malformed JSON' (whole list swallowed). POST-FIX GREEN — WARN 'Skipping contributed algorithm ... : malformed JSON', healthy algorithm present. Full mvnw test: 65 tests, 0 failures.
- Note: Mockito mock def logs name='null' id=0 in the skip warning — fine for unit test; real Hibernate entities have real values.
