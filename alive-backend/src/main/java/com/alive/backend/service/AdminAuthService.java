package com.alive.backend.service;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.domain.admin.AdminUser;
import com.alive.backend.domain.admin.AdminUserRepository;
import com.alive.backend.domain.admin.AdminUserStatus;
import com.alive.backend.dto.admin.AdminLoginRequest;
import com.alive.backend.dto.admin.AdminLoginResponse;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminTokenService adminTokenService;

    @Transactional(readOnly = true)
    public AdminLoginResponse login(AdminLoginRequest request) {
        AdminUser adminUser = adminUserRepository.findByUsername(request.username())
                .filter(user -> user.getStatus() == AdminUserStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(ErrorCode.ADMIN_INVALID_CREDENTIALS));
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.password(), adminUser.getPasswordHash())) {
            throw new BusinessException(ErrorCode.ADMIN_INVALID_CREDENTIALS);
        }
        return new AdminLoginResponse(
                adminUser.getId(),
                adminUser.getUsername(),
                adminUser.getDisplayName(),
                adminTokenService.generateToken(adminUser));
    }
}
