package com.graphapp.repository;

import com.graphapp.model.User;
import com.graphapp.model.Role;
import com.graphapp.model.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Page<User> findByRoleAndStatus(Role role, UserStatus status, Pageable pageable);

    List<User> findByRole(Role role);
}
