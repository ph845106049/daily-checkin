package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.AdminAuthenticationPrincipal;
import com.alive.backend.dto.admin.AdminEventDetailResponse;
import com.alive.backend.dto.admin.AdminEventSummaryResponse;
import com.alive.backend.service.AdminEventService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/events")
public class AdminEventController {

    private final AdminEventService adminEventService;

    @GetMapping
    public ApiResponse<List<AdminEventSummaryResponse>> list() {
        return ApiResponse.success(adminEventService.listEvents());
    }

    @GetMapping("/{eventId}")
    public ApiResponse<AdminEventDetailResponse> detail(@PathVariable Long eventId) {
        return ApiResponse.success(adminEventService.getEvent(eventId));
    }

    @PostMapping("/{eventId}/close")
    public ApiResponse<AdminEventDetailResponse> close(
            @PathVariable Long eventId, @AuthenticationPrincipal AdminAuthenticationPrincipal principal) {
        return ApiResponse.success(adminEventService.closeEvent(eventId, principal.adminId()));
    }
}
