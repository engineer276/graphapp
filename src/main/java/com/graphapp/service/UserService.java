package com.graphapp.service;

import com.graphapp.dto.UpdateProfileRequest;
import com.graphapp.dto.UserDTO;
import com.graphapp.dto.RoleUpgradeRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {
    Page<UserDTO> listUsers(String search, String role, String status, Pageable pageable);

    UserDTO getUser(Long userId);

    UserDTO updateRole(Long userId, String newRole);

    UserDTO updateStatus(Long userId, String newStatus);

    UserDTO changeAccessControl(Long userId, String newRole);

    List<RoleUpgradeRequestDTO> listRoleRequests();

    RoleUpgradeRequestDTO getMyRoleRequest(Long userId);

    RoleUpgradeRequestDTO approveRoleRequest(Long requestId, Long adminId);

    RoleUpgradeRequestDTO rejectRoleRequest(Long requestId, Long adminId, String reviewNote);

    void deleteUser(Long userId);

    void deleteUsers(List<Long> ids);

    long countTotal();

    UserDTO updateProfile(Long userId, UpdateProfileRequest request);
}
