package com.alive.backend.domain.notification;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationTaskRepository extends JpaRepository<NotificationTask, Long> {

    List<NotificationTask> findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc(String businessType, Long businessId);


    Optional<NotificationTask> findByAccessToken(String accessToken);

    interface DispatchCandidate {
        Long getId();
        Long getUserId();
        Long getEventId();
        int getRetryCount();
    }

    @Query("""
            select t.id as id, t.retryCount as retryCount, e.id as eventId,
                   case when t.businessType = 'CHECKIN_REMINDER' then t.businessId else e.userId end as userId
            from NotificationTask t
            left join SafetyEvent e on t.businessType = 'SAFETY_EVENT' and t.businessId = e.id
            where t.sendStatus in :statuses and t.retryCount < :maxRetries
            order by t.createdAt, t.id
            """)
    List<DispatchCandidate> findDispatchCandidates(
            Collection<NotificationSendStatus> statuses, int maxRetries, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<NotificationTask> findLockedById(Long id);

    @Query("""
            select t from NotificationTask t
            where t.businessType = 'CHECKIN_REMINDER' and t.businessId in :ids
              and (t.reminderDate >= :firstDay or (t.reminderDate is null and t.createdAt >= :since))
            """)
    List<NotificationTask> findRecentReminders(Collection<Long> ids, LocalDate firstDay, LocalDateTime since);

    @Query("""
            select e.userId from SafetyEvent e, NotificationTask t
            where t.businessType = 'SAFETY_EVENT' and t.businessId = e.id and t.accessToken = :token
            """)
    Optional<Long> findEventUserId(String token);

    @Modifying
    @Query(value = """
            update notification_task
            set access_token = null,
                send_status = case when send_status in ('PENDING', 'FAILED') then 'CANCELLED' else send_status end,
                updated_at = :now
            where business_type = 'SAFETY_EVENT' and receiver_type = 'GUARDIAN' and receiver_target = :mobile
              and business_id in (select id from safety_event where user_id = :userId)
              and (access_token is not null or send_status in ('PENDING', 'FAILED'))
            """, nativeQuery = true)
    int revokeGuardianNotifications(Long userId, String mobile, LocalDateTime now);
}
