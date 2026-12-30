package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.dto.guardian.CreateGuardianRequest;
import com.alive.backend.dto.guardian.GuardianResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GuardianService {

    private static final List<GuardianBindingStatus> CURRENT =
            List.of(GuardianBindingStatus.PENDING, GuardianBindingStatus.BOUND);

    private final GuardianBindingRepository guardianBindingRepository;
    private final AlertService alertService;
    private final UserAccountService userAccountService;
    private final AliveProperties aliveProperties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<GuardianResponse> listByUserId(Long userId) {
        userAccountService.getRequiredUser(userId);
        return guardianBindingRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GuardianResponse> listCurrent(Long userId) {
        userAccountService.getRequiredUser(userId);
        return currentBindings(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public GuardianResponse create(Long userId, CreateGuardianRequest request) {
        UserAccount user = userAccountService.getLockedUser(userId);
        if (sameNumber(user.getMobile(), request.mobile())) {
            throw new BusinessException(ErrorCode.GUARDIAN_SELF_BINDING);
        }
        List<GuardianBinding> bindings = currentBindings(userId);
        if (bindings.stream().anyMatch(binding -> sameNumber(binding.getMobile(), request.mobile()))) {
            throw new BusinessException(ErrorCode.GUARDIAN_ALREADY_EXISTS);
        }
        if (bindings.size() >= aliveProperties.getGuardian().getMaxBindings()) {
            throw new BusinessException(ErrorCode.GUARDIAN_LIMIT_REACHED);
        }

        GuardianBinding guardianBinding = GuardianBinding.builder()
                .userId(userId)
                .guardianName(request.guardianName().strip())
                .relationType(request.relationType().strip())
                .mobile(request.mobile())
                .mobileMasked(MaskingUtils.maskMobile(request.mobile()))
                .status(GuardianBindingStatus.PENDING)
                .build();

        return toResponse(guardianBindingRepository.save(guardianBinding));
    }

    @Transactional
    public GuardianResponse confirm(Long userId, Long guardianId) {
        userAccountService.getLockedUser(userId);
        GuardianBinding guardianBinding = getUserGuardian(userId, guardianId);
        if (guardianBinding.getStatus() == GuardianBindingStatus.BOUND) {
            return toResponse(guardianBinding);
        }
        if (guardianBinding.getStatus() != GuardianBindingStatus.PENDING) {
            throw new BusinessException(ErrorCode.GUARDIAN_UNBOUND);
        }
        guardianBinding.setStatus(GuardianBindingStatus.BOUND);
        guardianBinding.setVerifiedAt(LocalDateTime.now(clock).withNano(0));
        return toResponse(guardianBinding);
    }

    @Transactional
    public void delete(Long userId, Long guardianId) {
        UserAccount user = userAccountService.getLockedUser(userId);
        GuardianBinding guardianBinding = getUserGuardian(userId, guardianId);
        boolean wasBound = guardianBinding.getStatus() == GuardianBindingStatus.BOUND;
        guardianBinding.setStatus(GuardianBindingStatus.UNBOUND);
        if (wasBound) {
            alertService.revokeGuardianAndReroute(user, guardianBinding.getMobile());
        }
    }

    private List<GuardianBinding> currentBindings(Long userId) {
        return guardianBindingRepository.findAllByUserIdAndStatusInOrderByCreatedAtDescIdDesc(userId, CURRENT);
    }

    private boolean sameNumber(String first, String second) {
        return first.replace("+", "").equals(second.replace("+", ""));
    }

    private GuardianBinding getUserGuardian(Long userId, Long guardianId) {
        return guardianBindingRepository.findByIdAndUserId(guardianId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.GUARDIAN_NOT_FOUND));
    }

    private GuardianResponse toResponse(GuardianBinding guardianBinding) {
        return new GuardianResponse(
                guardianBinding.getId(),
                guardianBinding.getGuardianName(),
                guardianBinding.getRelationType(),
                guardianBinding.getMobileMasked(),
                guardianBinding.getStatus().name(),
                guardianBinding.getVerifiedAt());
    }
}
