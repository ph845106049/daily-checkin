package com.alive.backend.config;

import com.alive.backend.domain.admin.AdminUser;
import com.alive.backend.domain.admin.AdminUserRepository;
import com.alive.backend.domain.admin.AdminUserStatus;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class AdminBootstrap {

    private final AliveProperties aliveProperties;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public ApplicationRunner adminBootstrapRunner() {
        return args -> {
            String username = aliveProperties.getSecurity().getBootstrapAdminUsername();
            String password = aliveProperties.getSecurity().getBootstrapAdminPassword();
            if (password == null || password.isBlank() || adminUserRepository.existsByUsername(username)) {
                return;
            }
            if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("ALIVE_ADMIN_PASSWORD must be at least 12 characters and at most 72 UTF-8 bytes");
            }
            adminUserRepository.save(AdminUser.builder()
                    .username(username)
                    .passwordHash(passwordEncoder.encode(password))
                    .displayName(aliveProperties.getSecurity().getBootstrapAdminDisplayName())
                    .status(AdminUserStatus.ACTIVE)
                    .build());
        };
    }
}
