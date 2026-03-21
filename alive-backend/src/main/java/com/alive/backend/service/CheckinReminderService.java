package com.alive.backend.service;

import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.job.CheckinReminderScanResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CheckinReminderService {

    private static final String REMINDER_BUSINESS_TYPE = "CHECKIN_REMINDER";
    private static final String REMINDER_TEMPLATE_PREFIX = "checkin.reminder.hour.";

    private final UserAccountRepository userAccountRepository;
    private final CheckinRecordRepository checkinRecordRepository;
    private final NotificationTaskRepository notificationTaskRepository;
    private final Clock clock;
    private final AliveProperties aliveProperties;

    @Scheduled(cron = "${alive.jobs.checkin-reminder-scan-cron}")
    @Transactional
    public void scheduledCheckinReminderScan() {
        runReminderScan();
    }

    @Transactional
    public CheckinReminderScanResponse runReminderScan() {
        int matchedUsers = 0;
        int createdTasks = 0;
        List<UserAccount> activeUsers = userAccountRepository.findAllByStatus(UserStatus.ACTIVE);
        for (UserAccount user : activeUsers) {
            ZonedDateTime userNow = nowForUser(user.getTimezone());
            Optional<ReminderSlot> slot = resolveCurrentSlot(userNow);
            if (slot.isEmpty()) {
                continue;
            }

            matchedUsers++;
            if (notificationTaskRepository.existsByBusinessTypeAndBusinessIdAndTemplateCodeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                    REMINDER_BUSINESS_TYPE,
                    user.getId(),
                    slot.get().templateCode(),
                    toSystemLocalDateTime(slot.get().slotStart()),
                    toSystemLocalDateTime(slot.get().slotEnd()))) {
                continue;
            }

            if (hasCheckedInToday(user.getId(), userNow.toLocalDate())) {
                continue;
            }

            notificationTaskRepository.save(buildReminderTask(user, slot.get()));
            createdTasks++;
        }

        return new CheckinReminderScanResponse(activeUsers.size(), matchedUsers, createdTasks);
    }

    private NotificationTask buildReminderTask(UserAccount user, ReminderSlot slot) {
        return NotificationTask.builder()
                .businessType(REMINDER_BUSINESS_TYPE)
                .businessId(user.getId())
                .receiverType("USER")
                .receiverTarget(user.getMobile())
                .channel("SMS")
                .locale(user.getLanguageCode())
                .templateCode(slot.templateCode())
                .templateParams("{\"displayName\":\"" + user.getDisplayName() + "\",\"hour\":" + slot.hour() + "}")
                .sendStatus(NotificationSendStatus.PENDING)
                .retryCount(0)
                .build();
    }

    private boolean hasCheckedInToday(Long userId, LocalDate checkinDate) {
        return checkinRecordRepository.existsByUserIdAndCheckinDate(userId, checkinDate);
    }

    private Optional<ReminderSlot> resolveCurrentSlot(ZonedDateTime userNow) {
        return aliveProperties.getReminder().getHours().stream()
                .filter(this::isValidHour)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .filter(hour -> hour == userNow.getHour())
                .findFirst()
                .map(hour -> buildSlot(userNow, hour));
    }

    private ReminderSlot buildSlot(ZonedDateTime userNow, Integer hour) {
        ZonedDateTime slotStart = userNow.toLocalDate().atTime(hour, 0).atZone(userNow.getZone());
        return new ReminderSlot(hour, slotStart, slotStart.plusHours(1), templateCode(hour));
    }

    private LocalDateTime toSystemLocalDateTime(ZonedDateTime userTime) {
        return userTime.withZoneSameInstant(clock.getZone()).toLocalDateTime();
    }

    private ZonedDateTime nowForUser(String timezone) {
        ZoneId zoneId = ZoneId.of(StringUtils.hasText(timezone) ? timezone : "Asia/Shanghai");
        return ZonedDateTime.now(clock).withZoneSameInstant(zoneId);
    }

    private boolean isValidHour(Integer hour) {
        return hour != null && hour >= 0 && hour <= 23;
    }

    private String templateCode(Integer hour) {
        return REMINDER_TEMPLATE_PREFIX + String.format("%02d", hour);
    }

    private record ReminderSlot(Integer hour, ZonedDateTime slotStart, ZonedDateTime slotEnd, String templateCode) {
    }
}
