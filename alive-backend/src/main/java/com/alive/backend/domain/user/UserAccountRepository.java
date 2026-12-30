package com.alive.backend.domain.user;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserAccount> findLockedById(Long id);


    Optional<UserAccount> findByMobile(String mobile);

    boolean existsByIdAndStatus(Long id, UserStatus status);

    boolean existsByMobile(String mobile);
}
