package com.alive.backend.config;

import com.alive.backend.common.SecurityConstants;
import java.security.Principal;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record AdminAuthenticationPrincipal(Long adminId, String username, String displayName) implements Principal {

    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(SecurityConstants.ROLE_ADMIN));
    }

    @Override
    public String getName() {
        return username;
    }
}
