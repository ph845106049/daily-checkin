package com.alive.backend.service;

import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.event.SafetyEventTriggerType;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.job.MissedCheckinScanResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AlertService {

    private static final String SAFETY_EVENT_BUSINESS_TYPE = "SAFETY_EVENT";
    private static final List<SafetyEventStatus> ACTIVE_EVENT_STATUSES = List.of(
            SafetyEventStatus.PENDING_TRIGGER,
            SafetyEventStatus.TRIGGERED,
            SafetyEventStatus.NOTIFIED,
            SafetyEventStatus.UNREACHABLE);

    private final UserAccountRepository userAccountRepository;
    private final CheckinRecordRepository checkinRecordRepository;
    private final SafetyEventRepository safetyEventRepository;
    private final GuardianBindingRepository guardianBindingRepository;
    private final NotificationTaskRepository notificationTaskRepository;
    private final AliveProperties aliveProperties;
    private final Clock clock;

    @Scheduled(cron = "${alive.jobs.missed-checkin-scan-cron}")
    @Transactional
    public void scheduledMissedCheckinScan() {
        runMissedCheckinScan();
    }

    @Transactional
    public MissedCheckinScanResponse runMissedCheckinScan() {
        int createdEvents = 0;
        int updatedEvents = 0;
        int notificationTasks = 0;

        List<UserAccount> activeUsers = userAccountRepository.findAllByStatus(UserStatus.ACTIVE);
        for (UserAccount user : activeUsers) {
            LocalDate today = currentDateForUser(user.getTimezone());
            Optional<CheckinRecord> latestCheckin = checkinRecordRepository
                    .findFirstByUserIdOrderByCheckinDateDescCheckinTimeDesc(user.getId());
            LocalDate anchorDate = latestCheckin.map(CheckinRecord::getCheckinDate).orElseGet(() -> user.getCreatedAt()
                    .atZone(ZoneId.systemDefault())
                    .withZoneSameInstant(resolveZoneId(user.getTimezone()))
                    .toLocalDate());

            int missedDays = Math.max(0, (int) ChronoUnit.DAYS.between(anchorDate, today));
            if (missedDays < aliveProperties.getAlert().getThresholdDays()) {
                continue;
            }

            Optional<SafetyEvent> activeEvent = safetyEventRepository.findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
                    user.getId(), ACTIVE_EVENT_STATUSES);
            if (activeEvent.isPresent()) {
                SafetyEvent event = activeEvent.get();
                event.setMissedDays(missedDays);
                updatedEvents++;
                continue;
            }

            SafetyEvent event = safetyEventRepository.save(SafetyEvent.builder()
                    .userId(user.getId())
                    .eventDate(today)
                    .missedDays(missedDays)
                    .triggerType(SafetyEventTriggerType.MISSED_CHECKIN_THRESHOLD)
                    .status(SafetyEventStatus.TRIGGERED)
                    .latestCheckinAt(latestCheckin.map(CheckinRecord::getCheckinTime).orElse(null))
                    .build());
            createdEvents++;

            int createdTasks = createNotificationTasks(user, event);
            notificationTasks += createdTasks;
            if (createdTasks > 0) {
                event.setStatus(SafetyEventStatus.NOTIFIED);
            }
        }

        return new MissedCheckinScanResponse(activeUsers.size(), createdEvents, updatedEvents, notificationTasks);
    }

    private int createNotificationTasks(UserAccount user, SafetyEvent event) {
        List<GuardianBinding> guardians = guardianBindingRepository.findAllByUserIdAndStatusOrderByCreatedAtDesc(
                user.getId(), GuardianBindingStatus.BOUND);
        List<NotificationTask> tasks = new ArrayList<>();
        if (guardians.isEmpty()) {
            tasks.add(buildNotificationTask(
                    event,
                    "ADMIN",
                    aliveProperties.getAlert().getAdminReceiver(),
                    user.getLanguageCode(),
                    user.getDisplayName(),
                    event.getMissedDays()));
        } else {
            for (GuardianBinding guardian : guardians) {
                tasks.add(buildNotificationTask(
                        event,
                        "GUARDIAN",
                        guardian.getMobile(),
                        user.getLanguageCode(),
                        user.getDisplayName(),
                        event.getMissedDays()));
            }
        }
        notificationTaskRepository.saveAll(tasks);
        return tasks.size();
    }

    private NotificationTask buildNotificationTask(
            SafetyEvent event, String receiverType, String receiverTarget, String locale, String displayName, Integer missedDays) {
        return NotificationTask.builder()
                .businessType(SAFETY_EVENT_BUSINESS_TYPE)
                .businessId(event.getId())
                .receiverType(receiverType)
                .receiverTarget(receiverTarget)
                .channel("SMS")
                .locale(locale)
                .templateCode("safety.missed.checkin")
                .templateParams("{\"displayName\":\"" + displayName + "\",\"missedDays\":" + missedDays + "}")
                .accessToken(UUID.randomUUID().toString())
                .sendStatus(NotificationSendStatus.PENDING)
                .retryCount(0)
                .build();
    }

    private LocalDate currentDateForUser(String timezone) {
        return ZonedDateTime.now(clock).withZoneSameInstant(resolveZoneId(timezone)).toLocalDate();
    }

    private ZoneId resolveZoneId(String timezone) {
        return ZoneId.of(StringUtils.hasText(timezone) ? timezone : "Asia/Shanghai");
    }
}
