package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.UserAuthenticationPrincipal;
import com.alive.backend.dto.settings.UpdateLanguageRequest;
import com.alive.backend.dto.settings.UserSettingsResponse;
import com.alive.backend.service.UserAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app/settings")
public class SettingsController {

    private final UserAccountService userAccountService;

    @PutMapping("/language")
    public ApiResponse<UserSettingsResponse> updateLanguage(
            @AuthenticationPrincipal UserAuthenticationPrincipal principal,
            @Valid @RequestBody UpdateLanguageRequest request) {
        return ApiResponse.success(userAccountService.updateLanguage(principal.userId(), request));
    }
}
