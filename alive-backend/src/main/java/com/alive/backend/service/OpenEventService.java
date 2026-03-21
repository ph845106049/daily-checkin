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
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.open.OpenCheckinItem;
import com.alive.backend.dto.open.OpenEventResponse;
import com.alive.backend.dto.open.OpenFeedbackResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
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

    @Transactional(readOnly = true)
    public OpenEventResponse getEvent(String accessToken) {
        NotificationTask task = getRequiredNotification(accessToken);
        SafetyEvent event = getRequiredEvent(task);
        UserAccount user = userAccountService.getRequiredUser(event.getUserId());

        return new OpenEventResponse(
                event.getId(),
                user.getDisplayName(),
                user.getMobileMasked(),
                event.getMissedDays(),
                event.getStatus().name(),
                event.getEventDate(),
                event.getLatestCheckinAt(),
                task.getReceiverType(),
                resolveReceiverName(event.getUserId(), task),
                MaskingUtils.maskMobile(task.getReceiverTarget()),
                event.getUpdatedAt(),
                checkinService.listRecent(user.getId()).stream()
                        .map(this::toOpenCheckinItem)
                        .toList());
    }

    @Transactional
    public OpenFeedbackResponse confirmSafe(String accessToken) {
        NotificationTask task = getRequiredNotification(accessToken);
        SafetyEvent event = getRequiredEvent(task);
        if (event.getStatus() == SafetyEventStatus.SAFE_CONFIRMED || event.getStatus() == SafetyEventStatus.CLOSED) {
            return new OpenFeedbackResponse(
                    event.getId(), event.getStatus().name(), event.getClosedAt(), false, "Event already closed");
        }

        event.setStatus(SafetyEventStatus.SAFE_CONFIRMED);
        event.setClosedAt(LocalDateTime.now(clock));
        return new OpenFeedbackResponse(
                event.getId(), event.getStatus().name(), event.getClosedAt(), true, "Safety confirmed");
    }

    @Transactional
    public OpenFeedbackResponse markUnreachable(String accessToken) {
        NotificationTask task = getRequiredNotification(accessToken);
        SafetyEvent event = getRequiredEvent(task);
        if (event.getStatus() == SafetyEventStatus.SAFE_CONFIRMED || event.getStatus() == SafetyEventStatus.CLOSED) {
            return new OpenFeedbackResponse(
                    event.getId(), event.getStatus().name(), event.getClosedAt(), false, "Event already closed");
        }
        if (event.getStatus() == SafetyEventStatus.UNREACHABLE) {
            return new OpenFeedbackResponse(
                    event.getId(), event.getStatus().name(), event.getClosedAt(), false, "Already marked unreachable");
        }

        event.setStatus(SafetyEventStatus.UNREACHABLE);
        event.setClosedAt(null);
        return new OpenFeedbackResponse(
                event.getId(), event.getStatus().name(), event.getClosedAt(), true, "Marked as unreachable");
    }

    private NotificationTask getRequiredNotification(String accessToken) {
        NotificationTask task = notificationTaskRepository.findByAccessToken(accessToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!SAFETY_EVENT_BUSINESS_TYPE.equals(task.getBusinessType())) {
            throw new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
        return task;
    }

    private SafetyEvent getRequiredEvent(NotificationTask notificationTask) {
        return safetyEventRepository.findById(notificationTask.getBusinessId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
    }

    private String resolveReceiverName(Long userId, NotificationTask notificationTask) {
        if (!"GUARDIAN".equals(notificationTask.getReceiverType())) {
            return aliveProperties.getAlert().getAdminReceiver();
        }
        return guardianBindingRepository
                .findFirstByUserIdAndMobileAndStatus(userId, notificationTask.getReceiverTarget(), GuardianBindingStatus.BOUND)
                .map(this::toReceiverLabel)
                .orElse("Guardian");
    }

    private String toReceiverLabel(GuardianBinding guardianBinding) {
        return guardianBinding.getGuardianName() + " (" + guardianBinding.getRelationType() + ")";
    }

    private OpenCheckinItem toOpenCheckinItem(CheckinHistoryItem item) {
        return new OpenCheckinItem(item.checkinDate(), item.checkinTime());
    }
}
