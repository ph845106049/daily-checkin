package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.open.OpenCheckinItem;
import com.alive.backend.dto.open.OpenEventResponse;
import com.alive.backend.dto.open.OpenFeedbackResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OpenEventService {

    private static final String SAFETY_EVENT_BUSINESS_TYPE = "SAFETY_EVENT";

    private final NotificationTaskRepository notificationTaskRepository;
    private final SafetyEventRepository safetyEventRepository;
    private final GuardianBindingRepository guardianBindingRepository;
    private final UserAccountService userAccountService;
    private final CheckinService checkinService;
    private final AliveProperties aliveProperties;
    private final Clock clock;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OpenEventResponse getEvent(String accessToken) {
        OpenContext context = open(accessToken);
        NotificationTask task = context.task();
        SafetyEvent event = context.event();
        UserAccount user = context.user();

        return new OpenEventResponse(
                event.getId(),
                user.getDisplayName(),
                user.getMobileMasked(),
                event.getMissedDays(),
                event.getStatus().name(),
                event.getEventDate(),
                event.getLatestCheckinAt(),
                task.getFeedbackStatus(),
                task.getReceiverType(),
                context.receiverName(),
                MaskingUtils.maskMobile(task.getReceiverTarget()),
                event.getUpdatedAt(),
                checkinService.listForEvent(user.getId()).stream()
                        .filter(item -> !item.checkinDate().isAfter(event.getEventDate()))
                        .map(this::toOpenCheckinItem)
                        .toList());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OpenFeedbackResponse confirmSafe(String accessToken) {
        return applyFeedback(accessToken, SafetyEventStatus.SAFE_CONFIRMED);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OpenFeedbackResponse markUnreachable(String accessToken) {
        return applyFeedback(accessToken, SafetyEventStatus.UNREACHABLE);
    }

    private OpenContext open(String accessToken) {
        // Re-read the token after acquiring the user's lock, in case an unbind revoked it while we waited.
        Long userId = notificationTaskRepository.findEventUserId(accessToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
        UserAccount user = userAccountService.getLockedUser(userId);
        NotificationTask task = getRequiredNotification(accessToken);
        String receiverName = requiredReceiverName(userId, task);
        SafetyEvent event = safetyEventRepository.findLockedById(task.getBusinessId())
                .filter(item -> item.getUserId().equals(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
        if (task.getFirstViewedAt() == null) {
            task.setFirstViewedAt(LocalDateTime.now(clock));
        }
        return new OpenContext(user, task, event, receiverName);
    }

    private OpenFeedbackResponse applyFeedback(String accessToken, SafetyEventStatus target) {
        OpenContext context = open(accessToken);
        SafetyEvent event = context.event();
        if (!SafetyEventStatus.ACTIVE.contains(event.getStatus())) {
            return new OpenFeedbackResponse(
                    event.getId(), event.getStatus().name(), event.getClosedAt(), false, "Event already closed");
        }
        NotificationTask task = context.task();
        LocalDateTime now = LocalDateTime.now(clock);
        // A second guardian can report the same outcome. Repeated taps on the same link are idempotent.
        if (!target.name().equals(task.getFeedbackStatus())) {
            task.setFeedbackStatus(target.name());
            task.setFeedbackAt(now);
        }
        if (event.getStatus() == target) {
            return new OpenFeedbackResponse(
                    event.getId(), event.getStatus().name(), event.getClosedAt(), false, "Already marked unreachable");
        }

        boolean safe = target == SafetyEventStatus.SAFE_CONFIRMED;
        event.setStatus(target);
        event.setClosedAt(safe ? now : null);
        return new OpenFeedbackResponse(
                event.getId(), target.name(), event.getClosedAt(), true,
                safe ? "Safety confirmed" : "Marked as unreachable");
    }

    private NotificationTask getRequiredNotification(String accessToken) {
        NotificationTask task = notificationTaskRepository.findByAccessToken(accessToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
        LocalDateTime issuedAt = task.getSentAt() == null ? task.getCreatedAt() : task.getSentAt();
        long ttlHours = aliveProperties.getNotification().getOpenEventTtlHours();
        if (!SAFETY_EVENT_BUSINESS_TYPE.equals(task.getBusinessType())
                || !accessToken.equals(task.getAccessToken())
                || task.getSendStatus() == NotificationSendStatus.CANCELLED
                || !issuedAt.plusHours(ttlHours).isAfter(LocalDateTime.now(clock))) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
        return task;
    }

    private String requiredReceiverName(Long userId, NotificationTask notificationTask) {
        if ("ADMIN".equals(notificationTask.getReceiverType())
                && notificationTask.getReceiverTarget().equals(aliveProperties.getAlert().getAdminReceiver())) {
            return "System Admin";
        }
        if (!"GUARDIAN".equals(notificationTask.getReceiverType())) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
        return guardianBindingRepository
                .findFirstByUserIdAndMobileAndStatus(userId, notificationTask.getReceiverTarget(), GuardianBindingStatus.BOUND)
                .map(this::toReceiverLabel)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
    }

    private String toReceiverLabel(GuardianBinding guardianBinding) {
        return guardianBinding.getGuardianName() + " (" + guardianBinding.getRelationType() + ")";
    }

    private OpenCheckinItem toOpenCheckinItem(CheckinHistoryItem item) {
        return new OpenCheckinItem(item.checkinDate(), item.checkinTime());
    }

    private record OpenContext(UserAccount user, NotificationTask task, SafetyEvent event, String receiverName) {
    }
}
