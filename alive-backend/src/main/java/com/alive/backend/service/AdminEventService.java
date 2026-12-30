package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.admin.AdminEventDetailResponse;
import com.alive.backend.dto.admin.NotificationTaskResponse;
import java.time.Clock;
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
    private final NotificationTaskRepository notificationTaskRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AdminEventDetailResponse getEvent(Long eventId) {
        SafetyEvent event = getRequiredEvent(eventId);
        UserAccount user = userAccountService.getRequiredUser(event.getUserId());
        var guardians = guardianService.listByUserId(user.getId());
        var notifications = notificationTaskRepository
                .findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc(SAFETY_EVENT_BUSINESS_TYPE, event.getId())
                .stream()
                .map(task -> new NotificationTaskResponse(
                        task.getId(),
                        task.getReceiverType(),
                        "GUARDIAN".equals(task.getReceiverType()) || task.getReceiverTarget().matches("[+]?[0-9]{8,15}")
                                ? MaskingUtils.maskMobile(task.getReceiverTarget()) : task.getReceiverTarget(),
                        task.getChannel(),
                        task.getLocale(),
                        task.getTemplateCode(),
                        task.getSendStatus().name(),
                        task.getProviderMessageId(),
                        task.getFailureReason(),
                        task.getRetryCount(),
                        task.getSentAt(),
                        task.getFirstViewedAt(),
                        task.getFeedbackStatus(),
                        task.getFeedbackAt(),
                        task.getCreatedAt()))
                .toList();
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
                event.getAssignedAdminId(),
                event.getClosedAt(),
                guardians.stream().filter(g -> GuardianBindingStatus.BOUND.name().equals(g.status())).count(),
                notifications.size(),
                guardians,
                checkinService.listForEvent(user.getId()),
                notifications);
    }

    @Transactional
    public AdminEventDetailResponse closeEvent(Long eventId, Long adminId) {
        SafetyEvent event = safetyEventRepository.findLockedById(eventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
        if (SafetyEventStatus.ACTIVE.contains(event.getStatus())) {
            event.setStatus(SafetyEventStatus.CLOSED);
            event.setAssignedAdminId(adminId);
            event.setClosedAt(java.time.LocalDateTime.now(clock));
            safetyEventRepository.flush();
        }
        return getEvent(eventId);
    }

    private SafetyEvent getRequiredEvent(Long eventId) {
        return safetyEventRepository.findById(eventId).orElseThrow(() -> new BusinessException(ErrorCode.EVENT_NOT_FOUND));
    }
}
