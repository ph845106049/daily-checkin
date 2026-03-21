package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.dto.guardian.CreateGuardianRequest;
import com.alive.backend.dto.guardian.GuardianResponse;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GuardianService {

    private final GuardianBindingRepository guardianBindingRepository;
    private final UserAccountService userAccountService;
    private final AliveProperties aliveProperties;

    @Transactional(readOnly = true)
    public List<GuardianResponse> listByUserId(Long userId) {
        userAccountService.getRequiredUser(userId);
        return guardianBindingRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public GuardianResponse create(Long userId, CreateGuardianRequest request) {
        userAccountService.getRequiredUser(userId);
        long guardianCount = guardianBindingRepository.countByUserIdAndStatusIn(
                userId, List.of(GuardianBindingStatus.PENDING, GuardianBindingStatus.BOUND));
        if (guardianCount >= aliveProperties.getGuardian().getMaxBindings()) {
            throw new BusinessException(ErrorCode.GUARDIAN_LIMIT_REACHED);
        }

        GuardianBinding guardianBinding = GuardianBinding.builder()
                .userId(userId)
                .guardianName(request.guardianName().trim())
                .relationType(request.relationType().trim())
                .mobile(request.mobile())
                .mobileMasked(MaskingUtils.maskMobile(request.mobile()))
                .status(GuardianBindingStatus.PENDING)
                .build();

        return toResponse(guardianBindingRepository.save(guardianBinding));
    }

    @Transactional
    public GuardianResponse confirm(Long userId, Long guardianId) {
        userAccountService.getRequiredUser(userId);
        GuardianBinding guardianBinding = getUserGuardian(userId, guardianId);
        guardianBinding.setStatus(GuardianBindingStatus.BOUND);
        guardianBinding.setVerifiedAt(LocalDateTime.now());
        return toResponse(guardianBinding);
    }

    @Transactional
    public void delete(Long userId, Long guardianId) {
        userAccountService.getRequiredUser(userId);
        GuardianBinding guardianBinding = getUserGuardian(userId, guardianId);
        guardianBinding.setStatus(GuardianBindingStatus.UNBOUND);
    }

    private GuardianBinding getUserGuardian(Long userId, Long guardianId) {
        GuardianBinding guardianBinding = guardianBindingRepository.findById(guardianId)
                .orElseThrow(() -> new BusinessException(ErrorCode.GUARDIAN_NOT_FOUND));
        if (!guardianBinding.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.GUARDIAN_NOT_FOUND);
        }
        return guardianBinding;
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
