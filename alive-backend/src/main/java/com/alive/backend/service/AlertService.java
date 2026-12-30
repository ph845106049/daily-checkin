package com.alive.backend.service;

import com.alive.backend.common.UserTimeZones;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.event.SafetyEventTriggerType;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserScanRepository;
import com.alive.backend.dto.job.MissedCheckinScanResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final ActiveUserScan scan;
    private final UserScanRepository repository;
    private final SafetyEventRepository safetyEventRepository;
    private final NotificationTaskRepository notificationTaskRepository;
    private final AliveProperties aliveProperties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Scheduled(cron = "${alive.jobs.missed-checkin-scan-cron}")
    public void scheduledMissedCheckinScan() {
        runMissedCheckinScan();
    }

    public MissedCheckinScanResponse runMissedCheckinScan() {
        Instant now = clock.instant();
        Counts counts = new Counts();
        int scanned = scan.scan(zone -> true, users -> processBatch(users, now, counts));
        return new MissedCheckinScanResponse(scanned, counts.created, counts.updated, counts.tasks);
    }

    private void processBatch(List<UserAccount> users, Instant now, Counts counts) {
        Map<Long, Overdue> overdue = findOverdue(users, now);
        if (overdue.isEmpty()) {
            return;
        }
        updateExistingEvents(overdue, counts);
        if (overdue.isEmpty()) {
            return;
        }
        var guardians = repository.findGuardians(overdue.keySet(), GuardianBindingStatus.BOUND).stream()
                .collect(Collectors.groupingBy(GuardianBinding::getUserId));
        for (Overdue due : overdue.values()) {
            SafetyEvent event = safetyEventRepository.save(SafetyEvent.builder()
                    .userId(due.user().getId())
                    .eventDate(due.today())
                    .missedDays(due.missedDays())
                    .triggerType(SafetyEventTriggerType.MISSED_CHECKIN_THRESHOLD)
                    .status(SafetyEventStatus.NOTIFIED)
                    .latestCheckinAt(due.latestCheckin())
                    .build());
            counts.created++;
            counts.tasks += enqueueRecipients(event, due.user(), guardians.getOrDefault(due.user().getId(), List.of()));
        }
    }

    private Map<Long, Overdue> findOverdue(List<UserAccount> users, Instant now) {
        List<Long> ids = users.stream().map(UserAccount::getId).toList();
        var checkins = repository.findLatestCheckins(ids).stream()
                .collect(Collectors.toMap(CheckinRecord::getUserId, Function.identity()));
        Map<Long, Overdue> overdue = new LinkedHashMap<>();
        for (UserAccount user : users) {
            ZoneId zone = UserTimeZones.resolve(user.getTimezone());
            LocalDate today = now.atZone(zone).toLocalDate();
            CheckinRecord latest = checkins.get(user.getId());
            LocalDate anchor = latest != null ? latest.getCheckinDate()
                    : user.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(zone).toLocalDate();
            int missed = (int) ChronoUnit.DAYS.between(anchor, today);
            if (missed >= aliveProperties.getAlert().getThresholdDays()) {
                LocalDateTime dayStart = today.atStartOfDay(zone).withZoneSameInstant(clock.getZone()).toLocalDateTime();
                overdue.put(user.getId(), new Overdue(user, today, dayStart, missed,
                        latest == null ? null : latest.getCheckinTime()));
            }
        }
        return overdue;
    }

    private void updateExistingEvents(Map<Long, Overdue> overdue, Counts counts) {
        // An operator or guardian may have closed a previous alert earlier this local day.
        // A manual rerun must neither reopen that alert nor immediately create a replacement.
        LocalDate firstDay = overdue.values().stream().map(Overdue::today).min(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime since = overdue.values().stream().map(Overdue::dayStart).min(Comparator.naturalOrder()).orElseThrow();
        for (SafetyEvent event : repository.lockRelevantEvents(overdue.keySet(), SafetyEventStatus.ACTIVE, firstDay, since)) {
            Overdue due = overdue.get(event.getUserId());
            if (due == null) {
                continue;
            }
            if (SafetyEventStatus.ACTIVE.contains(event.getStatus())) {
                if (event.getMissedDays() != due.missedDays()) {
                    event.setMissedDays(due.missedDays());
                    counts.updated++;
                }
                overdue.remove(event.getUserId());
            } else if (event.getEventDate().equals(due.today())
                    || (event.getClosedAt() != null && !event.getClosedAt().isBefore(due.dayStart()))) {
                overdue.remove(event.getUserId());
            }
        }
    }

    // GuardianService holds the user lock and has already marked the binding unbound.
    void revokeGuardianAndReroute(UserAccount user, String mobile) {
        List<SafetyEvent> active = safetyEventRepository.findAllByUserIdAndStatusIn(
                user.getId(), SafetyEventStatus.ACTIVE);
        int revoked = notificationTaskRepository.revokeGuardianNotifications(
                user.getId(), mobile, LocalDateTime.now(clock));
        if (revoked == 0) {
            return;
        }
        for (SafetyEvent event : active) {
            var tasks = notificationTaskRepository.findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc(
                    "SAFETY_EVENT", event.getId());
            // Never duplicate a delivery when another task remains queued or was already sent.
            if (!tasks.isEmpty() && tasks.stream().allMatch(t -> t.getSendStatus() == NotificationSendStatus.CANCELLED)) {
                var bound = repository.findGuardians(List.of(user.getId()), GuardianBindingStatus.BOUND);
                enqueueRecipients(event, user, bound);
            }
        }
    }

    private int enqueueRecipients(SafetyEvent event, UserAccount user, List<GuardianBinding> bound) {
        if (bound.isEmpty()) {
            enqueue(event, user, "ADMIN", aliveProperties.getAlert().getAdminReceiver());
            return 1;
        }
        for (GuardianBinding guardian : bound) {
            enqueue(event, user, "GUARDIAN", guardian.getMobile());
        }
        return bound.size();
    }

    private void enqueue(SafetyEvent event, UserAccount user, String receiverType, String target) {
        notificationTaskRepository.save(NotificationTask.builder()
                .businessType("SAFETY_EVENT")
                .businessId(event.getId())
                .receiverType(receiverType)
                .receiverTarget(target)
                .channel("SMS")
                .locale(user.getLanguageCode())
                .templateCode("safety.missed.checkin")
                .templateParams(objectMapper.createObjectNode()
                        .put("displayName", user.getDisplayName())
                        .put("missedDays", event.getMissedDays()).toString())
                .accessToken(UUID.randomUUID().toString())
                .sendStatus(NotificationSendStatus.PENDING)
                .retryCount(0)
                .build());
    }

    private record Overdue(UserAccount user, LocalDate today, LocalDateTime dayStart,
                           int missedDays, LocalDateTime latestCheckin) {
    }

    private static class Counts {
        int created;
        int updated;
        int tasks;
    }
}
