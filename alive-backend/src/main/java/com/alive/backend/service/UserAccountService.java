package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.common.UserTimeZones;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.auth.AuthResponse;
import com.alive.backend.dto.auth.LoginRequest;
import com.alive.backend.dto.auth.RegisterRequest;
import com.alive.backend.dto.settings.UpdateLanguageRequest;
import com.alive.backend.dto.settings.UserSettingsResponse;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.DateTimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private static final String DEFAULT_LANGUAGE = "zh-CN";
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AliveProperties aliveProperties;
    private final UserTokenService userTokenService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        String timezone;
        try {
            timezone = UserTimeZones.parse(request.timezone()).getId();
        } catch (DateTimeException ex) {
            throw new BusinessException(ErrorCode.INVALID_TIMEZONE);
        }
        String language = normalizeLanguage(request.languageCode());
        if (userAccountRepository.existsByMobile(request.mobile())) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
        }

        UserAccount userAccount = UserAccount.builder()
                .mobile(request.mobile())
                .mobileMasked(MaskingUtils.maskMobile(request.mobile()))
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName().strip())
                .status(UserStatus.ACTIVE)
                .languageCode(language)
                .timezone(timezone)
                .build();

        try {
            return toAuthResponse(userAccountRepository.saveAndFlush(userAccount));
        } catch (DataIntegrityViolationException ex) {
            // A concurrent registration may have won the race after existsByMobile (H2 / MySQL).
            if (ex.getMostSpecificCause() instanceof SQLException sql
                    && ("23505".equals(sql.getSQLState()) || sql.getErrorCode() == 1062)) {
                throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount userAccount = userAccountRepository.findByMobile(request.mobile())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        if (userAccount.getStatus() != UserStatus.ACTIVE
                || request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES
                || !passwordEncoder.matches(request.password(), userAccount.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return toAuthResponse(userAccount);
    }

    @Transactional
    public UserSettingsResponse updateLanguage(Long userId, UpdateLanguageRequest request) {
        UserAccount userAccount = getLockedUser(userId);
        userAccount.setLanguageCode(normalizeLanguage(request.languageCode()));
        return new UserSettingsResponse(userAccount.getId(), userAccount.getLanguageCode(),
                UserTimeZones.resolve(userAccount.getTimezone()).getId());
    }

    @Transactional(readOnly = true)
    public UserAccount getRequiredUser(Long userId) {
        return userAccountRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    // Acquire this lock before any event locks to serialize changes for this user with the scanner.
    UserAccount getLockedUser(Long userId) {
        return userAccountRepository.findLockedById(userId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private String normalizeLanguage(String languageCode) {
        if (!StringUtils.hasText(languageCode)) {
            return DEFAULT_LANGUAGE;
        }
        return aliveProperties.getSupportedLanguages().stream()
                .filter(languageCode.strip()::equalsIgnoreCase)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.UNSUPPORTED_LANGUAGE));
    }

    private AuthResponse toAuthResponse(UserAccount userAccount) {
        return new AuthResponse(
                userAccount.getId(),
                userAccount.getDisplayName(),
                userAccount.getLanguageCode(),
                UserTimeZones.resolve(userAccount.getTimezone()).getId(),
                userTokenService.generateToken(userAccount));
    }
}
