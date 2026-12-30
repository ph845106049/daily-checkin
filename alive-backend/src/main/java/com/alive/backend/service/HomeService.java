package com.alive.backend.service;

import com.alive.backend.common.UserTimeZones;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.guardian.GuardianResponse;
import com.alive.backend.dto.home.HomeResponse;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HomeService {

    private final UserAccountService userAccountService;
    private final GuardianService guardianService;
    private final CheckinService checkinService;
    private final SafetyEventRepository safetyEventRepository;
    private final AliveProperties properties;

    @Transactional(readOnly = true)
    public HomeResponse getHome(Long userId) {
        UserAccount userAccount = userAccountService.getRequiredUser(userId);
        String timezone = UserTimeZones.resolve(userAccount.getTimezone()).getId();
        LocalDate today = checkinService.currentDateForUser(timezone);
        List<CheckinHistoryItem> recent = checkinService.listRecent(userId);
        List<GuardianResponse> guardians = guardianService.listCurrent(userId);
        return new HomeResponse(
                userAccount.getId(),
                userAccount.getDisplayName(),
                userAccount.getLanguageCode(),
                timezone,
                today,
                recent.stream().anyMatch(record -> today.equals(record.checkinDate())),
                guardians.stream().filter(item -> GuardianBindingStatus.BOUND.name().equals(item.status())).count(),
                safetyEventRepository
                        .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(userId, SafetyEventStatus.ACTIVE)
                        .map(event -> event.getStatus().name())
                        .orElse(null),
                guardians,
                recent,
                properties.getReminder().getHours().stream().distinct().sorted().toList(),
                properties.getAlert().getThresholdDays(),
                properties.getGuardian().getMaxBindings());
    }
}
