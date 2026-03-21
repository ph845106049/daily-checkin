package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.config.UserAuthenticationPrincipal;
import com.alive.backend.dto.home.HomeResponse;
import com.alive.backend.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app")
public class HomeController {

    private final HomeService homeService;

    @GetMapping("/home")
    public ApiResponse<HomeResponse> home(@AuthenticationPrincipal UserAuthenticationPrincipal principal) {
        return ApiResponse.success(homeService.getHome(principal.userId()));
    }
}
