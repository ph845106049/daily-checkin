package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.dto.open.OpenEventResponse;
import com.alive.backend.dto.open.OpenFeedbackResponse;
import com.alive.backend.service.OpenEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/open/events")
public class OpenEventController {

    private final OpenEventService openEventService;

    @GetMapping("/{accessToken}")
    public ApiResponse<OpenEventResponse> detail(@PathVariable String accessToken) {
        return ApiResponse.success(openEventService.getEvent(accessToken));
    }

    @PostMapping("/{accessToken}/safe-confirm")
    public ApiResponse<OpenFeedbackResponse> confirmSafe(@PathVariable String accessToken) {
        return ApiResponse.success(openEventService.confirmSafe(accessToken));
    }

    @PostMapping("/{accessToken}/unreachable")
    public ApiResponse<OpenFeedbackResponse> markUnreachable(@PathVariable String accessToken) {
        return ApiResponse.success(openEventService.markUnreachable(accessToken));
    }
}
