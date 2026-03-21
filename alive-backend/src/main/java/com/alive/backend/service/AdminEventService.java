package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.admin.AdminEventDetailResponse;
import com.alive.backend.dto.admin.AdminEventSummaryResponse;
import com.alive.backend.dto.admin.NotificationTaskResponse;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminEventService {

    private static final String SAFETY_EVENT_BUSINESS_TYPE = "SAFETY_EVENT";

    private final SafetyEventRepository safetyEventRepository;
    private final UserAccountService userAccountService;
    private final GuardianService guardianService;
    private final CheckinService checkinService;
    private final com.alive.backend.domain.guardian.GuardianBindingRepository guardianBindingRepository;
    private final NotificationTaskRepository notificationTaskRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AdminEventSummaryResponse> listEvents() {
        return safetyEventRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminEventDetailResponse getEvent(Long eventId) {
        SafetyEvent event = getRequiredEvent(eventId);
        UserAccount user = userAccountService.getRequiredUser(event.getUserId());
        return new AdminEventDetailResponse(
                event.getId(),
                user.getId(),
                user.getDisplayName(),
                user.getMobileMasked(),
                event.getMissedDays(),
                event.getStatus().name(),
                event.getEventDate(),
                event.getLatestCheckinAt(),
                event.getCreatedAt(),
                event.getUpdatedAt(),
                guardianBindingRepository.countByUserIdAndStatusIn(user.getId(), List.of(GuardianBindingStatus.BOUND)),
                notificationTaskRepository.countByBusinessTypeAndBusinessId(SAFETY_EVENT_BUSINESS_TYPE, event.getId()),
                guardianService.listByUserId(user.getId()),
                checkinService.listRecent(user.getId()),
                notificationTaskRepository
                        .findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc(SAFETY_EVENT_BUSINESS_TYPE, event.getId())
                        .stream()
                        .map(task -> new NotificationTaskResponse(
                                task.getId(),
                                task.getReceiverType(),
                                task.getReceiverTarget(),
                                task.getChannel(),
                                task.getLocale(),
                                task.getTemplateCode(),
                                task.getSendStatus().name(),
                                task.getProviderMessageId(),
                                task.getFailureReason(),
                                task.getRetryCount(),
                                task.getSentAt(),
                                task.getCreatedAt()))
                        .toList());
    }

    @Transactional
    public AdminEventDetailResponse closeEvent(Long eventId, Long adminId) {
        SafetyEvent event = getRequiredEvent(eventId);
        if (event.getStatus() != SafetyEventStatus.CLOSED) {
            event.setStatus(SafetyEventStatus.CLOSED);
            event.setAssignedAdminId(adminId);
            event.setClosedAt(java.time.LocalDateTime.now(clock));
        }
        return getEvent(eventId);
    }

    private SafetyEvent getRequiredEvent(Long eventId) {
        return safetyEventRepository.findById(eventId).orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
    }

    private AdminEventSummaryResponse toSummaryResponse(SafetyEvent event) {
        UserAccount user = userAccountService.getRequiredUser(event.getUserId());
        return new AdminEventSummaryResponse(
                event.getId(),
                user.getId(),
                user.getDisplayName(),
                user.getMobileMasked(),
                event.getMissedDays(),
                event.getStatus().name(),
                event.getEventDate(),
                event.getLatestCheckinAt(),
                guardianBindingRepository.countByUserIdAndStatusIn(user.getId(), List.of(GuardianBindingStatus.BOUND)),
                notificationTaskRepository.countByBusinessTypeAndBusinessId(SAFETY_EVENT_BUSINESS_TYPE, event.getId()),
                event.getCreatedAt());
    }
}
