@# learnings.md - notification-box-users

## 2026-08-03 Session start
- Plan read: 3 sequential todos (same file Notifications.jsx -> serial), F1-F3 final wave.
- Plan file on disk has UTF-8 mojibake: tabs = Tat ca / Algorithm da approve / Chua doc; button = Thu ngay (Try now). Translating in prompts.
- CLAUDE.md compliance: simplicity first, surgical changes, evidence required.

## 2026-08-03 Todo 1: tab bar filter (DONE)
- Added activeTab state ('all' | 'approved' | 'unread') + 3-tab bar (Tất cả / Algorithm đã approve / Chưa đọc) between header and list in Notifications.jsx.
- Filter: inline .filter() derived copy (approved -> n.type === 'ALGORITHM_APPROVED', unread -> !n.read); empty-state now keys off filtered.length (existing 'No notifications yet' block reused for filtered-empty).
- Styling: active bg-primary-600 text-white, inactive bg-gray-100 text-gray-600 (primary-600 #2563eb verified in tailwind.config.js; matches NotificationBell's existing primary usage).
- Card JSX untouched for Todo 2/3. Build: npm run build exits 0. GitNexus index was mid-rebuild (lbug lock error) - fell back to codegraph blast radius: page has zero external callers.

## 2026-08-03 Todo 2: "Thử ngay" button + GraphSelectionDialog (DONE)
- Inline GraphSelectionDialog component added to Notifications.jsx (plan allowed inline; kept 1 file, no new deps).
- Button "Thử ngay" rendered ONLY on n.type === 'ALGORITHM_APPROVED cards, styled bg-primary-600 text-white px-3 py-1 rounded text-sm. e.stopPropagation() prevents card handleClick (which would navigate to contributor edit page).
- Click -> markAsRead(n.id) + dialog opens + fetches graphs on-demand via graphAPI.getAll() (GET /user/graphs, existing fn in services/api.js — NOT modified). Loading/error/empty states minimal, spinner pattern copied from GraphList.
- Responsive: window.matchMedia('(max-width: 768px)') recomputed per render (no useMediaQuery in codebase, no resize listener — ponytail). Mobile = bottom sheet (rounded-t-2xl), desktop = centered modal. Visual language reused from ImportGraphModal (fixed inset-0 bg-black bg-opacity-50 z-50 + white card + X button).
- Select graph -> navigate('/user/graphs/'+id+'?algorithm='+relatedId) (param name 'algorithm' is the Todo 3 contract). "Tạo graph mới" -> navigate('/user/graphs/new'). No auto-run, no search, no confirmation.
- Close paths: graph select (navigate away), backdrop click, X button, Escape key.
- Type badge: text-xs px-2 py-0.5 rounded-full bg-gray-100 text-gray-600, 'Directed'/'Undirected' (same mapping as GraphList).
- serena insert_before_symbol FAILED on this file ("path is ignored" — project ignore config); replace_content works fine on ignored paths. Todo 3: use replace_content, not symbol-level edits.
- Verified: npm run build exits 0; npx eslint src/pages/Notifications.jsx clean. Commit 9559e09 (Todo 1) untouched, tab bar untouched.

## 2026-08-03 Todo 3: wire navigation + mark-as-read (DONE - zero code changes)
- (A) handleClick + tab filter VERIFIED working: filtered is an inline .filter() derived from live store notifications; markAsRead (notificationStore) updates store state after API call -> clicked unread item re-renders out of the 'unread' tab automatically. No re-render hack needed.
- (B) 'Th? ngay' mark-as-read VERIFIED present: openGraphDialog calls markAsRead(notification.id) first line. No duplication.
- (C) AlgorithmPanel has NO pre-select prop: signature is ({ graphId, vertices }), selectedSlug is local useState(''), no URL reading anywhere (checked AlgorithmCategorySection usage too). Per plan guardrail: SKIPPED pre-select, ZERO changes to GraphViewer.jsx/AlgorithmPanel.jsx. Navigation /user/graphs/:id?algorithm=<relatedId> already works.
- Contract verified end-to-end: ALGORITHM_APPROVED seeded with relatedId = algorithm definition id (AlgorithmContributionServiceImpl.java: def.getId()); handleSelectGraph passes it as ?algorithm=; handleClick routes to /contributor/algorithms/:id/edit (also algorithm id). Param name 'algorithm' matches between Notifications and the (unread, but intended) GraphViewer contract.
- GraphViewer reads :id via useParams() only; no useSearchParams present. Pre-select left unimplemented - plan-allowed skip; if a future todo wants it: add prop to AlgorithmPanel first (guardrail), then useSearchParams('algorithm') in GraphViewer.
- Impact: GitNexus lbug lock again (index mid-rebuild); fell back to codegraph blast radius - GraphViewer has 1 caller (App.jsx), no covering tests. Zero edits made so no real impact.
- Verification: npm run build exits 0 (vite build, 4.99s; CJS deprecation warning on stderr is noise).
- Result: NO files changed -> no commit per plan ("if zero changes needed, no commit - report back"). Next: Final Wave F1-F3 can proceed.

## 2026-08-03 F1: Plan compliance audit - VERDICT: APPROVE
- Audited commits 9559e09 (Todo 1) + 2468025 (Todo 2) vs plan scope. Todo 3 = zero changes (AlgorithmPanel = ({ graphId, vertices }), selectedSlug local useState, no pre-select prop - plan-authorized skip).
- Diff scope: git diff cd9cbc8..HEAD touches ONLY frontend/src/pages/Notifications.jsx (160 insertions). notificationStore.js + api.js diff-empty. Commit messages match plan's commit strategy.
- Must-have (all PASS): tab bar (activeTab 'all'|'approved'|'unread'; approved -> n.type==='ALGORITHM_APPROVED', unread -> !n.read; active bg-primary-600 text-white / inactive bg-gray-100 text-gray-600; between header and list; labels Tat ca / Algorithm da approve / Chua doc); Thu ngay only on ALGORITHM_APPROVED with e.stopPropagation(); markAsRead first line in handleClick and openGraphDialog; dialog fetches graphAPI.getAll() on open, name + Directed/Undirected badge, Tao graph moi -> /user/graphs/new; matchMedia('(max-width: 768px)') -> bottom sheet vs centered modal; navigate(`/user/graphs/${graph.id}?algorithm=${dialogNotification.relatedId}`) - pre-select skipped per guardrail.
- Must-NOT (all PASS): no new notification types; no backend changes; no new endpoints (existing graphAPI.getAll()); no search/filter in dialog; no auto-run (handleSelectGraph only navigates); no confirmation dialog; no new Zustand actions (store diff empty).
- Contract sanity: ALGORITHM_APPROVED relatedId = algorithm definition id (backend seeder), ?algorithm=<relatedId> correct.
- F1 scope note: code quality/style left to F2; build left to F3.




## 2026-08-03 F2 Code Quality Review (9559e09 + 2468025): APPROVE
- VERDICT: APPROVE (2 MINOR, 3 NITPICK, no blockers).
- Verified: package.json unchanged both commits (no new deps); imports only Plus/X (lucide-react, existing) + graphAPI (existing services/api.js). btn-primary is a real class defined in frontend/src/index.css:11, used in 12+ files. primary-600 #2563eb in tailwind.config.js. Store: only pre-existing fetchNotifications/markAsRead/markAllAsRead, no new actions. Zero TODO/FIXME/HACK/console.log/@ts-ignore in file.
- Dialog: role=dialog + aria-modal=true; backdrop is SIBLING of shell (not parent) so inside-clicks cannot bubble to backdrop (better than ImportGraphModal's child-in-backdrop layout); Escape effect cleanup correct, deps [onClose]. matchMedia-per-render ponytail comment fine (dialog unmounts on close). Fetch on-demand w/ loading/error/empty states; error pattern matches ImportGraphModal. bg-white on bg-gray-50 light page = consistent (page does not use night/ink tokens).
- Thử ngay: stopPropagation verified; card-as-div onClick is pre-existing. Unread dot still renders standalone for non-approved (flex-col wrapper, mt-2 retained). Filter mapping approved/unread/all correct; empty state keys off filtered.length.
- Vietnamese strings proper UTF-8 in committed code (mojibake was only in the plan file).
- MINOR 1: Escape keydown listener attached whenever page is mounted (dialog rendered unconditionally; useEffect runs before if(!notification) return null). Escape with dialog closed = no-op setState (React bails). Fix: guard inside effect.
- MINOR 2: onClose inline arrow = new identity per parent render -> effect re-subscribes during dialog-open state churn. Harmless; could useCallback.
- NITPICK: no focus trap/aria-labelledby (matches ImportGraphModal); VN tab labels vs EN page headers (plan-mandated strings, app-wide bilingual); ?algorithm=undefined edge unreachable (ALGORITHM_APPROVED always has relatedId, verified in learnings).
- Size: 160 lines in 1 file (now ~253). Larger than plan estimate (~120 across 4 files) but page+dialog in one file is within codebase norms (AlgorithmEditor 500+). Not egregious.

## 2026-08-03 Follow-up fix: notification bell missing on dark standalone page headers (DONE)
- Bug: user report "header has no notification icon to click". Root cause (evidence, no browser loop possible - auth wall; diagnosis used route structure + header rendering + contrast judgment):
  - NotificationBell (only functional bell: unread badge + dropdown + 'View All Notifications' -> /notifications) is rendered ONLY in the 3 light layouts (User/Contributor/AdminLayout, pattern: <div class='flex items-center gap-3'><NotificationBell />...).
  - 3 standalone dark pages each own an inline <header> and had NO functional bell:
    - ProfilePage.jsx:51-55 (/user/profile, standalone route in App.jsx - NOT under UserLayout): right slot empty.
    - ChangeRolePage.jsx:113-126 (/user/change-role, standalone): right slot was empty <div class='w-16' /> spacer.
    - AlgorithmLibrary.jsx:312-333: had a DECORATIVE static <button><Bell/></button> (no onClick/dropdown/unread - clicking did nothing). NOTE: AlgorithmLibrary is NOT imported in App.jsx = dead/unrouted page; fixed anyway for consistency (same-size fix), flagged for future.
- Contrast judgment: default bell text-gray-600 on #0B0E14 ~2.5:1 (poor); hover:bg-gray-100 flashes light square on dark. Fix = wrapper div w/ Tailwind arbitrary variant (NotificationBell takes NO className prop - do not redesign it):
  - ProfilePage/ChangeRolePage (raw-hex palette): [&_button]:text-gray-400 [&_button]:hover:text-gray-100 [&_button]:hover:bg-white/10 (gray-400 == page's muted label #9CA3AF).
  - AlgorithmLibrary (token palette): [&_button]:text-ink-soft [&_button]:hover:text-accent [&_button]:hover:bg-night-elevated (mirrors adjacent HelpCircle button).
- Also removed now-unused lucide Bell import in AlgorithmLibrary (ESLint --max-warnings 0).
- Verification: npm run build exit 0 (7.16s, chunk-size warning is pre-existing noise); npx eslint on the 3 files clean. Commit 96abf56 (3 files, +12/-5). Left .omo/ + screenshot untracked per rules.
- Pattern for future: dark headers with justify-between -> put bell in the right slot wrapped in [&_button] variant for contrast; light headers just <NotificationBell /> directly.
