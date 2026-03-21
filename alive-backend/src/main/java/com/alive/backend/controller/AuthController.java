package com.alive.backend.controller;

import com.alive.backend.common.ApiResponse;
import com.alive.backend.dto.auth.AuthResponse;
import com.alive.backend.dto.auth.LoginRequest;
import com.alive.backend.dto.auth.RegisterRequest;
import com.alive.backend.service.UserAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app/auth")
public class AuthController {

    private final UserAccountService userAccountService;

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(userAccountService.register(request));
    }

    @PostMapping("/login/password")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(userAccountService.login(request));
    }
}
