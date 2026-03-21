package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.dto.job.CheckinReminderScanResponse;
import com.alive.backend.dto.job.MissedCheckinScanResponse;
import com.alive.backend.dto.job.NotificationDispatchResponse;
import com.alive.backend.service.AlertService;
import com.alive.backend.service.CheckinReminderService;
import com.alive.backend.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/jobs")
public class AdminJobController {

    private final AlertService alertService;
    private final CheckinReminderService checkinReminderService;
    private final NotificationDispatchService notificationDispatchService;

    @PostMapping("/checkin-reminder-scan")
    public ApiResponse<CheckinReminderScanResponse> runCheckinReminderScan() {
        return ApiResponse.success(checkinReminderService.runReminderScan());
    }

    @PostMapping("/missed-checkin-scan")
    public ApiResponse<MissedCheckinScanResponse> runMissedCheckinScan() {
        return ApiResponse.success(alertService.runMissedCheckinScan());
    }

    @PostMapping("/notification-dispatch")
    public ApiResponse<NotificationDispatchResponse> runNotificationDispatch() {
        return ApiResponse.success(notificationDispatchService.runPendingDispatch());
    }
}
