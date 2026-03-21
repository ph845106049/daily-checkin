package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.checkin.CheckinResponse;
import com.alive.backend.dto.checkin.CreateCheckinRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CheckinService {

    private final CheckinRecordRepository checkinRecordRepository;
    private final SafetyEventRepository safetyEventRepository;
    private final UserAccountService userAccountService;
    private final Clock clock;

    @Transactional
    public CheckinResponse create(Long userId, CreateCheckinRequest request) {
        UserAccount userAccount = userAccountService.getRequiredUser(userId);
        ZonedDateTime userNow = nowForUser(userAccount.getTimezone());
        LocalDate checkinDate = userNow.toLocalDate();
        if (checkinRecordRepository.existsByUserIdAndCheckinDate(userAccount.getId(), checkinDate)) {
            throw new BusinessException(ErrorCode.CHECKIN_ALREADY_DONE);
        }

        CheckinRecord checkinRecord = CheckinRecord.builder()
                .userId(userAccount.getId())
                .checkinDate(checkinDate)
                .checkinTime(userNow.toLocalDateTime())
                .timezone(userAccount.getTimezone())
                .messageText(request.messageText())
                .build();
        CheckinRecord savedRecord = checkinRecordRepository.save(checkinRecord);

        boolean closedActiveEvent = closeActiveEvents(userAccount.getId(), userNow.toLocalDateTime());
        return new CheckinResponse(
                savedRecord.getId(), savedRecord.getCheckinDate(), savedRecord.getCheckinTime(), closedActiveEvent);
    }

    @Transactional(readOnly = true)
    public List<CheckinHistoryItem> listRecent(Long userId) {
        userAccountService.getRequiredUser(userId);
        return checkinRecordRepository.findTop5ByUserIdOrderByCheckinDateDescCheckinTimeDesc(userId).stream()
                .map(record -> new CheckinHistoryItem(
                        record.getId(), record.getCheckinDate(), record.getCheckinTime(), record.getMessageText()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean hasCheckedInToday(Long userId, String timezone) {
        LocalDate today = nowForUser(timezone).toLocalDate();
        return checkinRecordRepository.existsByUserIdAndCheckinDate(userId, today);
    }

    @Transactional(readOnly = true)
    public LocalDate currentDateForUser(String timezone) {
        return nowForUser(timezone).toLocalDate();
    }

    private ZonedDateTime nowForUser(String timezone) {
        ZoneId zoneId = ZoneId.of(StringUtils.hasText(timezone) ? timezone : "Asia/Shanghai");
        return ZonedDateTime.now(clock).withZoneSameInstant(zoneId);
    }

    private boolean closeActiveEvents(Long userId, LocalDateTime latestCheckinAt) {
        List<SafetyEvent> activeEvents = safetyEventRepository.findAllByUserIdAndStatusIn(
                userId,
                List.of(
                        SafetyEventStatus.PENDING_TRIGGER,
                        SafetyEventStatus.TRIGGERED,
                        SafetyEventStatus.NOTIFIED,
                        SafetyEventStatus.UNREACHABLE));
        activeEvents.forEach(event -> {
            event.setStatus(SafetyEventStatus.SAFE_CONFIRMED);
            event.setLatestCheckinAt(latestCheckinAt);
            event.setClosedAt(LocalDateTime.now(clock));
        });
        return !activeEvents.isEmpty();
    }
}
