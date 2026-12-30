package com.alive.backend.domain.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    Optional<AdminUser> findByUsername(String username);

    boolean existsByIdAndStatus(Long id, AdminUserStatus status);

    boolean existsByUsername(String username);
}
