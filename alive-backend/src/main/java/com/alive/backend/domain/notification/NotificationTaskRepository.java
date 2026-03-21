package com.alive.backend.domain.notification;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTaskRepository extends JpaRepository<NotificationTask, Long> {

    List<NotificationTask> findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc(String businessType, Long businessId);

    long countByBusinessTypeAndBusinessId(String businessType, Long businessId);

    Optional<NotificationTask> findByAccessToken(String accessToken);

    List<NotificationTask> findBySendStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
            Collection<NotificationSendStatus> statuses, Integer retryCount, Pageable pageable);

    boolean existsByBusinessTypeAndBusinessIdAndTemplateCodeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String businessType,
            Long businessId,
            String templateCode,
            LocalDateTime createdAtStart,
            LocalDateTime createdAtEnd);
}
