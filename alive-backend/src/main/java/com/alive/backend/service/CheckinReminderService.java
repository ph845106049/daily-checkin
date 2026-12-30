package com.alive.backend.service;

import com.alive.backend.common.UserTimeZones;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserScanRepository;
import com.alive.backend.dto.job.CheckinReminderScanResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CheckinReminderService {

    private final ActiveUserScan scan;
    private final UserScanRepository repository;
    private final NotificationTaskRepository tasks;
    private final Clock clock;
    private final AliveProperties aliveProperties;
    private final ObjectMapper objectMapper;

    @Scheduled(cron = "${alive.jobs.checkin-reminder-scan-cron}")
    public void scheduledCheckinReminderScan() {
        runReminderScan();
    }

    public CheckinReminderScanResponse runReminderScan() {
        Instant now = clock.instant();
        List<Integer> hours = aliveProperties.getReminder().getHours();
        Counts counts = new Counts();
        int scanned = scan.scan(
                timezone -> hours.contains(now.atZone(UserTimeZones.resolve(timezone)).getHour()),
                users -> {
                    counts.matched += users.size();
                    counts.created += processBatch(users, now);
                });
        return new CheckinReminderScanResponse(scanned, counts.matched, counts.created);
    }

    private int processBatch(List<UserAccount> users, Instant now) {
        Map<Long, Slot> pending = new LinkedHashMap<>();
        for (UserAccount user : users) {
            ZonedDateTime local = now.atZone(UserTimeZones.resolve(user.getTimezone()));
            String template = String.format(Locale.ROOT, "checkin.reminder.hour.%02d", local.getHour());
            pending.put(user.getId(), new Slot(user, local, template));
        }

        // At a single instant there are at most three local dates worldwide.
        var byDate = pending.values().stream().collect(Collectors.groupingBy(Slot::day,
                Collectors.mapping(slot -> slot.user().getId(), Collectors.toList())));
        byDate.forEach((date, ids) -> repository.findCheckedInUsers(ids, date).forEach(pending::remove));
        if (pending.isEmpty()) {
            return 0;
        }

        LocalDate firstDay = byDate.keySet().stream().min(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime since = pending.values().stream()
                .map(slot -> slot.day().atStartOfDay(slot.local().getZone()).toInstant())
                .min(Comparator.naturalOrder()).orElseThrow()
                .atZone(ZoneId.systemDefault()).toLocalDateTime();
        for (NotificationTask previous : tasks.findRecentReminders(pending.keySet(), firstDay, since)) {
            Slot slot = pending.get(previous.getBusinessId());
            if (slot != null && slot.template().equals(previous.getTemplateCode())
                    && slot.day().equals(reminderDate(previous, slot.local().getZone()))) {
                pending.remove(previous.getBusinessId());
            }
        }
        pending.values().forEach(this::enqueue);
        return pending.size();
    }

    static LocalDate reminderDate(NotificationTask task, ZoneId userZone) {
        // Before V5, only the server-local creation timestamp was persisted.
        return task.getReminderDate() != null ? task.getReminderDate()
                : task.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(userZone).toLocalDate();
    }

    private void enqueue(Slot slot) {
        UserAccount user = slot.user();
        tasks.save(NotificationTask.builder()
                .businessType("CHECKIN_REMINDER")
                .businessId(user.getId())
                .receiverType("USER")
                .receiverTarget(user.getMobile())
                .channel("SMS")
                .locale(user.getLanguageCode())
                .templateCode(slot.template())
                .reminderDate(slot.day())
                .templateParams(objectMapper.createObjectNode()
                        .put("displayName", user.getDisplayName())
                        .put("hour", slot.local().getHour()).toString())
                .sendStatus(NotificationSendStatus.PENDING)
                .retryCount(0)
                .build());
    }

    private record Slot(UserAccount user, ZonedDateTime local, String template) {
        LocalDate day() {
            return local.toLocalDate();
        }
    }

    private static class Counts {
        int matched;
        int created;
    }
}
