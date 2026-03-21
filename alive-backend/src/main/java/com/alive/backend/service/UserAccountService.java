package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.auth.AuthResponse;
import com.alive.backend.dto.auth.LoginRequest;
import com.alive.backend.dto.auth.RegisterRequest;
import com.alive.backend.dto.settings.UpdateLanguageRequest;
import com.alive.backend.dto.settings.UserSettingsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private static final String DEFAULT_LANGUAGE = "zh-CN";
    private static final String DEFAULT_TIMEZONE = "Asia/Shanghai";

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AliveProperties aliveProperties;
    private final UserTokenService userTokenService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userAccountRepository.existsByMobile(request.mobile())) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
        }

        UserAccount userAccount = UserAccount.builder()
                .mobile(request.mobile())
                .mobileMasked(MaskingUtils.maskMobile(request.mobile()))
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName().trim())
                .status(UserStatus.ACTIVE)
                .languageCode(normalizeLanguage(request.languageCode()))
                .timezone(resolveTimezone(request.timezone()))
                .build();

        UserAccount saved = userAccountRepository.save(userAccount);
        return toAuthResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount userAccount = userAccountRepository.findByMobile(request.mobile())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), userAccount.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return toAuthResponse(userAccount);
    }

    @Transactional
    public UserSettingsResponse updateLanguage(Long userId, UpdateLanguageRequest request) {
        UserAccount userAccount = getRequiredUser(userId);
        userAccount.setLanguageCode(normalizeLanguage(request.languageCode()));
        return new UserSettingsResponse(userAccount.getId(), userAccount.getLanguageCode(), userAccount.getTimezone());
    }

    @Transactional(readOnly = true)
    public UserAccount getRequiredUser(Long userId) {
        return userAccountRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private String normalizeLanguage(String languageCode) {
        if (!StringUtils.hasText(languageCode)) {
            return DEFAULT_LANGUAGE;
        }
        if (!aliveProperties.supportsLanguage(languageCode)) {
            throw new BusinessException(ErrorCode.UNSUPPORTED_LANGUAGE);
        }
        return languageCode;
    }

    private String resolveTimezone(String timezone) {
        return StringUtils.hasText(timezone) ? timezone : DEFAULT_TIMEZONE;
    }

    private AuthResponse toAuthResponse(UserAccount userAccount) {
        return new AuthResponse(
                userAccount.getId(),
                userAccount.getDisplayName(),
                userAccount.getLanguageCode(),
                userAccount.getTimezone(),
                userTokenService.generateToken(userAccount));
    }
}
