package com.alive.backend.config;

import com.alive.backend.domain.admin.AdminUser;
import com.alive.backend.domain.admin.AdminUserRepository;
import com.alive.backend.domain.admin.AdminUserStatus;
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
            if (adminUserRepository.existsByUsername(username)) {
                return;
            }
            adminUserRepository.save(AdminUser.builder()
                    .username(username)
                    .passwordHash(passwordEncoder.encode(aliveProperties.getSecurity().getBootstrapAdminPassword()))
                    .displayName(aliveProperties.getSecurity().getBootstrapAdminDisplayName())
                    .status(AdminUserStatus.ACTIVE)
                    .build());
        };
    }
}
