package com.alive.backend.domain.event;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SafetyEventRepository extends JpaRepository<SafetyEvent, Long> {

    Optional<SafetyEvent> findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
            Long userId, Collection<SafetyEventStatus> statuses);

    List<SafetyEvent> findAllByUserIdAndStatusIn(Long userId, Collection<SafetyEventStatus> statuses);

    List<SafetyEvent> findAllByOrderByCreatedAtDesc();
}
