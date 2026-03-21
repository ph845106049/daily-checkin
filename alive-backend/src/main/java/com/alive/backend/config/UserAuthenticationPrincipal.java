package com.alive.backend.config;

import com.alive.backend.common.SecurityConstants;
import java.security.Principal;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record UserAuthenticationPrincipal(Long userId, String displayName) implements Principal {

    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(SecurityConstants.ROLE_USER));
    }

    @Override
    public String getName() {
        return String.valueOf(userId);
    }
}
