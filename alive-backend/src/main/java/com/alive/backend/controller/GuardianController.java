package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.UserAuthenticationPrincipal;
import com.alive.backend.dto.guardian.CreateGuardianRequest;
import com.alive.backend.dto.guardian.GuardianResponse;
import com.alive.backend.service.GuardianService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app/guardians")
public class GuardianController {

    private final GuardianService guardianService;

    @GetMapping
    public ApiResponse<List<GuardianResponse>> list(@AuthenticationPrincipal UserAuthenticationPrincipal principal) {
        return ApiResponse.success(guardianService.listByUserId(principal.userId()));
    }

    @PostMapping
    public ApiResponse<GuardianResponse> create(
            @AuthenticationPrincipal UserAuthenticationPrincipal principal,
            @Valid @RequestBody CreateGuardianRequest request) {
        return ApiResponse.success(guardianService.create(principal.userId(), request));
    }

    @PostMapping("/{guardianId}/confirm")
    public ApiResponse<GuardianResponse> confirm(
            @PathVariable Long guardianId, @AuthenticationPrincipal UserAuthenticationPrincipal principal) {
        return ApiResponse.success(guardianService.confirm(principal.userId(), guardianId));
    }

    @DeleteMapping("/{guardianId}")
    public ApiResponse<Void> delete(
            @PathVariable Long guardianId, @AuthenticationPrincipal UserAuthenticationPrincipal principal) {
        guardianService.delete(principal.userId(), guardianId);
        return ApiResponse.success();
    }
}
