package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.AdminAuthenticationPrincipal;
import com.alive.backend.domain.event.AdminEventQueryRepository;
import com.alive.backend.dto.admin.AdminEventDetailResponse;
import com.alive.backend.dto.admin.AdminEventPage;
import com.alive.backend.dto.admin.AdminEventStats;
import com.alive.backend.dto.admin.AdminEventSummaryResponse;
import com.alive.backend.service.AdminEventService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/events")
public class AdminEventController {

    private final AdminEventService adminEventService;
    private final AdminEventQueryRepository queries;

    @GetMapping("/page")
    public ApiResponse<AdminEventPage> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "") @Size(max = 32) String status,
            @RequestParam(defaultValue = "") @Size(max = 64) String keyword) {
        return ApiResponse.success(queries.search(page, size, status, keyword));
    }

    @GetMapping("/stats")
    public ApiResponse<AdminEventStats> stats() {
        return ApiResponse.success(queries.stats());
    }

    @GetMapping
    public ApiResponse<List<AdminEventSummaryResponse>> list() {
        return ApiResponse.success(queries.listAll());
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
