package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.job.NotificationDispatchResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationDispatchService {

    private static final String SAFETY_EVENT_BUSINESS_TYPE = "SAFETY_EVENT";
    private static final String CHECKIN_REMINDER_BUSINESS_TYPE = "CHECKIN_REMINDER";

    private final NotificationTaskRepository notificationTaskRepository;
    private final SafetyEventRepository safetyEventRepository;
    private final UserAccountService userAccountService;
    private final NotificationTemplateService notificationTemplateService;
    private final NotificationSender notificationSender;
    private final com.alive.backend.config.AliveProperties aliveProperties;
    private final Clock clock;

    @Scheduled(cron = "${alive.jobs.notification-dispatch-cron}")
    @Transactional
    public void scheduledDispatch() {
        runPendingDispatch();
    }

    @Transactional
    public NotificationDispatchResponse runPendingDispatch() {
        int batchSize = aliveProperties.getNotification().getDispatchBatchSize();
        int maxRetries = aliveProperties.getNotification().getMaxRetries();
        List<NotificationTask> tasks = notificationTaskRepository.findBySendStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
                List.of(NotificationSendStatus.PENDING, NotificationSendStatus.FAILED),
                maxRetries,
                PageRequest.of(0, batchSize));

        int sentTasks = 0;
        int failedTasks = 0;
        for (NotificationTask task : tasks) {
            try {
                DispatchContext context = resolveDispatchContext(task);
                NotificationMessage message = notificationTemplateService.render(task, context.userAccount(), context.event());
                NotificationSendResult result = notificationSender.send(task, message);
                task.setSendStatus(NotificationSendStatus.SENT);
                task.setProviderMessageId(result.providerMessageId());
                task.setFailureReason(null);
                task.setSentAt(LocalDateTime.now(clock));
                sentTasks++;
            } catch (BusinessException | IllegalStateException ex) {
                markFailed(task, ex.getMessage());
                failedTasks++;
            }
        }

        return new NotificationDispatchResponse(tasks.size(), sentTasks, failedTasks);
    }

    private DispatchContext resolveDispatchContext(NotificationTask task) {
        return switch (task.getBusinessType()) {
            case SAFETY_EVENT_BUSINESS_TYPE -> {
                SafetyEvent event = safetyEventRepository.findById(task.getBusinessId())
                        .orElseThrow(() -> new IllegalStateException("Safety event not found: " + task.getBusinessId()));
                yield new DispatchContext(userAccountService.getRequiredUser(event.getUserId()), event);
            }
            case CHECKIN_REMINDER_BUSINESS_TYPE ->
                new DispatchContext(userAccountService.getRequiredUser(task.getBusinessId()), null);
            default -> throw new IllegalStateException("Unsupported business type: " + task.getBusinessType());
        };
    }

    private void markFailed(NotificationTask task, String message) {
        task.setSendStatus(NotificationSendStatus.FAILED);
        task.setRetryCount(task.getRetryCount() + 1);
        task.setFailureReason(truncate(message));
    }

    private String truncate(String message) {
        if (message == null || message.length() <= 500) {
            return message;
        }
        return message.substring(0, 500);
    }

    private record DispatchContext(UserAccount userAccount, SafetyEvent event) {
    }
}
