package com.alive.backend.service;

import com.alive.backend.common.UserTimeZones;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.notification.NotificationTaskRepository.DispatchCandidate;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.job.NotificationDispatchResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatchService {

    private static final List<NotificationSendStatus> DISPATCHABLE =
            List.of(NotificationSendStatus.PENDING, NotificationSendStatus.FAILED);

    private final NotificationTaskRepository tasks;
    private final SafetyEventRepository events;
    private final UserAccountRepository users;
    private final GuardianBindingRepository guardians;
    private final CheckinRecordRepository checkins;
    private final NotificationTemplateService notificationTemplateService;
    private final NotificationSender notificationSender;
    private final AliveProperties aliveProperties;
    private final TransactionOperations transactions;
    private final Clock clock;

    @Scheduled(cron = "${alive.jobs.notification-dispatch-cron}")
    public void scheduledDispatch() {
        runPendingDispatch();
    }

    public NotificationDispatchResponse runPendingDispatch() {
        var settings = aliveProperties.getNotification();
        var candidates = tasks.findDispatchCandidates(DISPATCHABLE, settings.getMaxRetries(),
                PageRequest.ofSize(settings.getDispatchBatchSize()));

        int sent = 0;
        int failed = 0;
        int cancelled = 0;
        for (DispatchCandidate candidate : candidates) {
            // Commit one outcome at a time. A later failure must not roll back earlier deliveries.
            NotificationSendStatus outcome = transactions.execute(tx -> dispatch(candidate));
            if (outcome == NotificationSendStatus.SENT) {
                sent++;
            } else if (outcome == NotificationSendStatus.FAILED) {
                failed++;
            } else if (outcome == NotificationSendStatus.CANCELLED) {
                cancelled++;
            }
        }
        return new NotificationDispatchResponse(sent + failed + cancelled, sent, failed, cancelled);
    }

    private NotificationSendStatus dispatch(DispatchCandidate candidate) {
        // Match the lock order of check-in, feedback and guardian removal.
        UserAccount user = candidate.getUserId() == null ? null : users.findLockedById(candidate.getUserId()).orElse(null);
        SafetyEvent event = candidate.getEventId() == null ? null : events.findLockedById(candidate.getEventId()).orElse(null);
        NotificationTask task = tasks.findLockedById(candidate.getId()).orElse(null);
        if (task == null || !DISPATCHABLE.contains(task.getSendStatus())
                || task.getRetryCount() != candidate.getRetryCount()) {
            return null; // A concurrent dispatcher already processed this attempt.
        }
        if (!isStillRelevant(task, user, event)) {
            task.setSendStatus(NotificationSendStatus.CANCELLED);
            task.setAccessToken(null);
            task.setFailureReason(null);
            return task.getSendStatus();
        }

        try {
            NotificationMessage message = notificationTemplateService.render(task, user, event);
            NotificationSendResult result = notificationSender.send(task, message);
            task.setProviderMessageId(result.providerMessageId());
            task.setFailureReason(null);
            task.setSentAt(LocalDateTime.now(clock));
            task.setSendStatus(NotificationSendStatus.SENT);
        } catch (RuntimeException ex) {
            // Provider exception text can include the recipient, message and access token.
            String reason = "Notification delivery failed (" + ex.getClass().getSimpleName() + ")";
            task.setSendStatus(NotificationSendStatus.FAILED);
            task.setRetryCount(task.getRetryCount() + 1);
            task.setFailureReason(reason);
            log.warn("Task {} attempt {}: {}", task.getId(), task.getRetryCount(), reason);
        }
        return task.getSendStatus();
    }

    private boolean isStillRelevant(NotificationTask task, UserAccount user, SafetyEvent event) {
        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            return false;
        }
        if ("CHECKIN_REMINDER".equals(task.getBusinessType())) {
            ZoneId zone = UserTimeZones.resolve(user.getTimezone());
            LocalDate today = LocalDate.now(clock.withZone(zone));
            return today.equals(CheckinReminderService.reminderDate(task, zone))
                    && user.getMobile().equals(task.getReceiverTarget())
                    && !checkins.existsByUserIdAndCheckinDate(user.getId(), today);
        }
        if (event == null || !SafetyEventStatus.ACTIVE.contains(event.getStatus()) || task.getAccessToken() == null) {
            return false;
        }
        return ("ADMIN".equals(task.getReceiverType()) && task.getReceiverTarget().equals(aliveProperties.getAlert().getAdminReceiver()))
                || ("GUARDIAN".equals(task.getReceiverType()) && guardians.findFirstByUserIdAndMobileAndStatus(
                        user.getId(), task.getReceiverTarget(), GuardianBindingStatus.BOUND).isPresent());
    }
}
