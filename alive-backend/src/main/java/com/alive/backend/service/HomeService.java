package com.alive.backend.service;

import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.home.HomeResponse;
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
    private final com.alive.backend.domain.guardian.GuardianBindingRepository guardianBindingRepository;
    private final com.alive.backend.domain.event.SafetyEventRepository safetyEventRepository;

    @Transactional(readOnly = true)
    public HomeResponse getHome(Long userId) {
        UserAccount userAccount = userAccountService.getRequiredUser(userId);
        return new HomeResponse(
                userAccount.getId(),
                userAccount.getDisplayName(),
                userAccount.getLanguageCode(),
                userAccount.getTimezone(),
                checkinService.currentDateForUser(userAccount.getTimezone()),
                checkinService.hasCheckedInToday(userAccount.getId(), userAccount.getTimezone()),
                guardianBindingRepository.countByUserIdAndStatusIn(userId, List.of(GuardianBindingStatus.BOUND)),
                safetyEventRepository
                        .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
                                userId,
                                List.of(
                                        SafetyEventStatus.PENDING_TRIGGER,
                                        SafetyEventStatus.TRIGGERED,
                                        SafetyEventStatus.NOTIFIED,
                                        SafetyEventStatus.UNREACHABLE))
                        .map(event -> event.getStatus().name())
                        .orElse(null),
                guardianService.listByUserId(userId),
                checkinService.listRecent(userId));
    }
}
