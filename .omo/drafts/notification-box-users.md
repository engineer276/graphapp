---
slug: notification-box-users
status: awaiting-approval
intent: clear
review_required: false
pending-action: start-work
approach: Frontend-only tab filter + "Try it" button + responsive graph selection dialog on Notifications page
---

# Draft: notification-box-users

## Components (topology ledger)
| id | outcome | status | evidence path |
|---|---|---|---|
| Notifications.jsx | Tab bar filter + "Thử ngay" button + graph selection dialog | active | frontend/src/pages/Notifications.jsx |
| GraphSelectionDialog | Responsive modal/sheet for graph selection | active | inline in Notifications.jsx |
| GraphViewer.jsx | Read algorithmId from query param for pre-select | deferred | frontend/src/pages/User/GraphViewer.jsx |

## Open assumptions (announced defaults)
| assumption | adopted default | rationale | reversible? |
|---|---|---|---|
| Use existing ALGORITHM_APPROVED type | Yes | No backend changes needed | Yes |
| Responsive breakpoint 768px | Yes | Standard mobile breakpoint | Yes |

## Findings (cited - path:lines)
- `ALGORITHM_APPROVED` type exists in `NOTIFICATION_ICONS` map (Notifications.jsx:14)
- `notificationStore.js` has `markAsRead`, `fetchNotifications` actions
- `api.js` has graph endpoints for fetching user graphs
- `AlgorithmPanel.jsx` may or may not support pre-select prop

## Decisions (with rationale)
- Frontend only — least risk, existing notification type covers the use case
- Tab bar filter — clearest UX for 3 filter options
- Modal desktop / full-sheet mobile — standard responsive pattern

## Scope IN
- Notifications.jsx: tab bar + "Thử ngay" button + graph dialog
- GraphViewer.jsx: read query param for algorithm pre-select (if supported)

## Scope OUT (Must NOT have)
- No backend changes
- No new notification types
- No search/filter in graph dialog
- No auto-run algorithm

## Open questions
None — all resolved via grilling.

## Approval gate
status: awaiting-approval
