package com.alive.backend.domain.event;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SafetyEventRepository extends JpaRepository<SafetyEvent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SafetyEvent> findLockedById(Long id);

    Optional<SafetyEvent> findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
            Long userId, Collection<SafetyEventStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SafetyEvent> findAllByUserIdAndStatusIn(Long userId, Collection<SafetyEventStatus> statuses);
}
