package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.UserAuthenticationPrincipal;
import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.checkin.CheckinResponse;
import com.alive.backend.dto.checkin.CreateCheckinRequest;
import com.alive.backend.service.CheckinService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app/checkins")
public class CheckinController {

    private final CheckinService checkinService;

    @PostMapping
    public ApiResponse<CheckinResponse> create(
            @AuthenticationPrincipal UserAuthenticationPrincipal principal,
            @Valid @RequestBody(required = false) CreateCheckinRequest request) {
        return ApiResponse.success(checkinService.create(
                principal.userId(), request == null ? new CreateCheckinRequest(null) : request));
    }

    @GetMapping
    public ApiResponse<List<CheckinHistoryItem>> list(@AuthenticationPrincipal UserAuthenticationPrincipal principal) {
        return ApiResponse.success(checkinService.listRecent(principal.userId()));
    }
}
