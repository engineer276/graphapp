package com.graphapp.service;

import com.graphapp.dto.RoleUpgradeRequestDTO;
import com.graphapp.model.Role;
import com.graphapp.model.RoleUpgradeRequest;
import com.graphapp.model.UpgradeStatus;
import com.graphapp.model.User;
import com.graphapp.model.UserStatus;
import com.graphapp.repository.RoleUpgradeRequestRepository;
import com.graphapp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleUpgradeRequestRepository roleUpgradeRequestRepository;
    @Mock
    private ActivityLogService activityLogService;
    @Mock
    private NotificationService notificationService;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(
                userRepository, roleUpgradeRequestRepository, activityLogService, notificationService);
    }

    private RoleUpgradeRequest pendingRequest(Long id, Long userId) {
        return RoleUpgradeRequest.builder()
                .id(id)
                .userId(userId)
                .requestedRole(Role.CONTRIBUTOR)
                .status(UpgradeStatus.PENDING)
                .reason("want to contribute")
                .build();
    }

    private User user(Long id, Role role) {
        return User.builder()
                .id(id)
                .email("u" + id + "@test.com")
                .username("user" + id)
                .password("x")
                .displayName("User " + id)
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    void approveRoleRequest_setsReviewedAtAndPromotesRole() {
        RoleUpgradeRequest req = pendingRequest(10L, 5L);
        User u = user(5L, Role.USER);
        when(roleUpgradeRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RoleUpgradeRequestDTO dto = service.approveRoleRequest(10L, 99L);

        assertEquals("APPROVED", dto.getStatus());
        assertNotNull(dto.getReviewedAt());
        assertEquals(99L, dto.getReviewedBy());
        assertEquals(Role.CONTRIBUTOR, u.getRole());
    }

    @Test
    void rejectRoleRequest_setsReviewNoteAndReviewedAtAndStatus() {
        RoleUpgradeRequest req = pendingRequest(11L, 5L);
        when(roleUpgradeRequestRepository.findById(11L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        RoleUpgradeRequestDTO dto = service.rejectRoleRequest(11L, 99L, "CV lacks graph-algo experience");

        assertEquals("REJECTED", dto.getStatus());
        assertEquals("CV lacks graph-algo experience", dto.getReviewNote());
        assertNotNull(dto.getReviewedAt());
        assertEquals(99L, dto.getReviewedBy());
    }

    @Test
    void rejectRoleRequest_sendsNotificationWithNote() {
        RoleUpgradeRequest req = pendingRequest(12L, 5L);
        when(roleUpgradeRequestRepository.findById(12L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        service.rejectRoleRequest(12L, 99L, "CV lacks graph-algo experience");

        verify(notificationService).createNotification(
                eq(5L),
                eq("ROLE_UPGRADE_REJECTED"),
                anyString(),
                contains("CV lacks graph-algo experience"),
                eq(12L));
    }

    @Test
    void approveRoleRequest_sendsNotification() {
        RoleUpgradeRequest req = pendingRequest(13L, 5L);
        when(roleUpgradeRequestRepository.findById(13L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.approveRoleRequest(13L, 99L);

        verify(notificationService).createNotification(
                eq(5L),
                eq("ROLE_UPGRADE_APPROVED"),
                anyString(),
                anyString(),
                eq(13L));
    }

    @Test
    void rejectRoleRequest_nullNoteStillSucceeds() {
        RoleUpgradeRequest req = pendingRequest(14L, 5L);
        when(roleUpgradeRequestRepository.findById(14L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        RoleUpgradeRequestDTO dto = service.rejectRoleRequest(14L, 99L, null);

        assertEquals("REJECTED", dto.getStatus());
        assertNotNull(dto.getReviewedAt());

        ArgumentCaptor<String> msgCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationService).createNotification(
                eq(5L), eq("ROLE_UPGRADE_REJECTED"), anyString(), msgCaptor.capture(), eq(14L));
        assertFalse(msgCaptor.getValue().contains("Reason:"));
    }

    @Test
    void approveRoleRequest_missingUserThrows() {
        RoleUpgradeRequest req = pendingRequest(15L, 5L);
        when(roleUpgradeRequestRepository.findById(15L)).thenReturn(Optional.of(req));
        when(roleUpgradeRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.approveRoleRequest(15L, 99L));
        assertTrue(ex.getMessage().contains("User not found"));
    }

    @Test
    void listRoleRequests_returnsOnlyPending() {
        RoleUpgradeRequest pending = pendingRequest(1L, 5L);
        when(roleUpgradeRequestRepository.findByStatus(UpgradeStatus.PENDING))
                .thenReturn(List.of(pending));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        List<RoleUpgradeRequestDTO> list = service.listRoleRequests();

        assertEquals(1, list.size());
        assertEquals("PENDING", list.get(0).getStatus());
        verify(roleUpgradeRequestRepository).findByStatus(UpgradeStatus.PENDING);
    }

    @Test
    void getMyRoleRequest_returnsLatest() {
        RoleUpgradeRequest req = pendingRequest(20L, 5L);
        when(roleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc(5L))
                .thenReturn(Optional.of(req));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        RoleUpgradeRequestDTO dto = service.getMyRoleRequest(5L);

        assertEquals("PENDING", dto.getStatus());
        assertEquals(20L, dto.getId());
        verify(roleUpgradeRequestRepository).findTopByUserIdOrderByCreatedAtDesc(5L);
    }

    @Test
    void getMyRoleRequest_returnsLatestWhenMultiple() {
        RoleUpgradeRequest rejected = RoleUpgradeRequest.builder()
                .id(22L)
                .userId(5L)
                .requestedRole(Role.CONTRIBUTOR)
                .status(UpgradeStatus.REJECTED)
                .reason("again")
                .reviewNote("still insufficient")
                .build();
        when(roleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc(5L))
                .thenReturn(Optional.of(rejected));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, Role.USER)));

        RoleUpgradeRequestDTO dto = service.getMyRoleRequest(5L);

        assertEquals("REJECTED", dto.getStatus());
        assertEquals(22L, dto.getId());
    }

    @Test
    void getMyRoleRequest_404WhenNone() {
        when(roleUpgradeRequestRepository.findTopByUserIdOrderByCreatedAtDesc(5L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.getMyRoleRequest(5L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
