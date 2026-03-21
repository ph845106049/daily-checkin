package com.alive.backend.domain.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    java.util.List<UserAccount> findAllByStatus(UserStatus status);

    Optional<UserAccount> findByMobile(String mobile);

    boolean existsByMobile(String mobile);
}
