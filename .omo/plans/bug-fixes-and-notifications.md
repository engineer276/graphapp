# Plan: Bug Fixes and Notifications System

## Intent: CLEAR
## Status: completed

## Overview

Fix 5 reported issues in the Graph Algorithm System and add a notification system for admin-contributor and admin-user communication.

---

## Issue 1: User Role Change Feature

**Current State**: `ChangeRolePage.jsx` exists and allows USER to request upgrade to CONTRIBUTOR via form (reason + CV upload).

**Problem**: The user mentioned "Thiếu phần change role của User" - this likely means the role change functionality is incomplete or missing proper integration.

**Action**: Verify and ensure the Change Role page is properly integrated:
- Ensure the route `/user/change-role` is accessible from the user profile page
- Verify the backend endpoints work correctly
- Add a button/link in the Profile page to navigate to Change Role page

**Files to modify**:
- `frontend/src/pages/ProfilePage.jsx` - Add "Change Role" button

---

## Issue 2: Algorithm Review Detail - Remove Redundant Tabs

**Current State**: `AlgorithmReviewDetail.jsx` has tabs: Overview, Input Parameters, Processing Logic, Visualization, Test Results

**Problem**: Input Parameters and Visualization tabs are redundant and should be removed.

**Action**:
1. Remove "Input Parameters" and "Visualization" from the TABS array
2. Keep: Overview, Processing Logic, Test Results
3. Ensure Run Tests button works properly

**Files to modify**:
- `frontend/src/pages/Admin/AlgorithmReviewDetail.jsx`

---

## Issue 3: Notifications System

**Current State**: No notification system exists.

**Requirements**:
- When admin requests changes → Contributor gets notification
- When admin rejects → Contributor gets notification  
- When admin approves → Contributor gets notification
- When new algorithm is submitted → User gets notification

**Backend Changes**:

### 3.1 Create Notification Entity
```java
// src/main/java/com/graphapp/model/Notification.java
@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private Long userId;  // Recipient
    private String type;  // ALGORITHM_APPROVED, ALGORITHM_REJECTED, ALGORITHM_CHANGES_REQUESTED, NEW_ALGORITHM_SUBMITTED
    private String title;
    private String message;
    private Long relatedId;  // Algorithm ID or other related entity
    private boolean read;
    private LocalDateTime createdAt;
}
```

### 3.2 Create Notification Repository
```java
// src/main/java/com/graphapp/repository/NotificationRepository.java
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFalse(Long userId);
    void markAllAsReadByUserId(Long userId);
}
```

### 3.3 Create Notification Service
```java
// src/main/java/com/graphapp/service/NotificationService.java
public interface NotificationService {
    List<NotificationDTO> getUserNotifications(Long userId);
    long getUnreadCount(Long userId);
    void markAsRead(Long notificationId);
    void markAllAsRead(Long userId);
    void createNotification(Long userId, String type, String title, String message, Long relatedId);
}
```

### 3.4 Create Notification Controller
```java
// src/main/java/com/graphapp/controller/NotificationController.java
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getNotifications() { ... }
    
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount() { ... }
    
    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) { ... }
    
    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() { ... }
}
```

### 3.5 Add Notification Triggers

**In `AdminDashboardServiceImpl.java`** (for algorithm reviews):
```java
// After approve/reject/request changes
notificationService.createNotification(
    algorithm.getSubmittedBy(),
    "ALGORITHM_APPROVED",  // or ALGORITHM_REJECTED, ALGORITHM_CHANGES_REQUESTED
    "Algorithm " + action,
    "Your algorithm '" + algorithm.getName() + "' has been " + action.toLowerCase(),
    algorithm.getId()
);
```

**In `ContributionController.java`** (for new submissions):
```java
// After successful submission
notificationService.createNotification(
    adminUserId,  // Need to get admin user ID
    "NEW_ALGORITHM_SUBMITTED",
    "New Algorithm Submitted",
    "A new algorithm '" + request.getName() + "' has been submitted for review",
    algorithm.getId()
);
```

---

## Issue 4: Graph Builder - Remove Live Preview

**Current State**: `GraphBuilder.jsx` has a Live Preview section using `GraphCanvas` component.

**Problem**: User wants to remove the Live Preview and keep only the form.

**Action**:
1. Remove the preview-related state and logic from `GraphBuilder.jsx`
2. Remove the `GraphCanvas` import and usage
3. Remove the `graphAPI.preview()` call
4. Simplify the layout to show only the form
5. Remove the `onFormDataChange` prop from `GraphGeneratorForm` (no longer needed)

**Files to modify**:
- `frontend/src/pages/User/GraphBuilder.jsx`
- `frontend/src/components/GraphGeneratorForm.jsx` (remove `onFormDataChange` prop)

---

## Issue 5: Fix "Failed to Load Algorithms" Error

**Current State**: `AlgorithmPanel.jsx` uses `useAlgorithmCompatibility` hook which calls `/user/algorithms/available`.

**Problem**: The API call fails with "Failed to load algorithms".

**Possible Causes**:
1. Authentication issue - user not logged in or token expired
2. CORS issue
3. Backend endpoint not working
4. Network issue

**Action**:
1. Check the API endpoint `/user/algorithms/available` in `AlgorithmController.java`
2. Verify the endpoint requires `ROLE_USER` permission
3. Check if the frontend is sending the correct authentication headers
4. Add better error handling in the hook

**Files to check/modify**:
- `frontend/src/hooks/useAlgorithmCompatibility.js`
- `frontend/src/services/api.js`
- `src/main/java/com/graphapp/controller/AlgorithmController.java`

**Debug Steps**:
1. Check browser console for the exact error
2. Check network tab for the API request/response
3. Verify the backend is running and accessible
4. Check if the user is authenticated

---

## Implementation Order

1. **Phase 1 - Quick Fixes** (Issues 2, 4, 5)
   - Fix Algorithm Review Detail tabs
   - Fix Graph Builder Live Preview
   - Debug and fix Failed to Load Algorithms

2. **Phase 2 - Notification System** (Issue 3)
   - Create backend notification system
   - Create frontend notification components
   - Add notification triggers

3. **Phase 3 - Integration** (Issue 1)
   - Verify and fix User Role Change feature
   - Test all changes end-to-end

---

## Files to Create

### Backend
- `src/main/java/com/graphapp/model/Notification.java`
- `src/main/java/com/graphapp/repository/NotificationRepository.java`
- `src/main/java/com/graphapp/service/NotificationService.java`
- `src/main/java/com/graphapp/service/NotificationServiceImpl.java`
- `src/main/java/com/graphapp/controller/NotificationController.java`
- `src/main/java/com/graphapp/dto/NotificationDTO.java`

### Frontend
- `frontend/src/store/notificationStore.js`
- `frontend/src/components/NotificationBell.jsx`
- `frontend/src/pages/Notifications.jsx`

---

## Files to Modify

### Backend
- `src/main/java/com/graphapp/service/AdminDashboardServiceImpl.java` - Add notification triggers
- `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java` - Add notification triggers
- `src/main/java/com/graphapp/controller/ContributionController.java` - Add notification on submission

### Frontend
- `frontend/src/pages/Admin/AlgorithmReviewDetail.jsx` - Remove tabs
- `frontend/src/pages/User/GraphBuilder.jsx` - Remove Live Preview
- `frontend/src/components/GraphGeneratorForm.jsx` - Remove onFormDataChange
- `frontend/src/pages/ProfilePage.jsx` - Add Change Role button
- `frontend/src/App.jsx` - Add notification routes
- `frontend/src/components/Header.jsx` - Add notification bell

---

## Acceptance Criteria

1. ✅ Algorithm Review Detail shows only: Overview, Processing Logic, Test Results
2. ✅ Graph Builder shows only the form (no Live Preview)
3. ✅ Run Algorithm panel loads algorithms without error
4. ✅ Notifications page shows notifications for contributors and users
5. ✅ Admin actions (approve, reject, request changes) trigger notifications
6. ✅ New algorithm submissions trigger notifications to admins
7. ✅ User can access Change Role page from profile

---

## Final Verification Wave

- [x] F1. Test Algorithm Review Detail - verify tabs are correct
- [x] F2. Test Graph Builder - verify Live Preview is removed
- [x] F3. Test Run Algorithm - verify algorithms load correctly
- [x] F4. Test Notifications - verify notifications are created and displayed
- [x] F5. Test User Role Change - verify the feature works end-to-end
