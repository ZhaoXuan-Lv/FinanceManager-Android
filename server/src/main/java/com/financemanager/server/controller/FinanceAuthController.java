package com.financemanager.server.controller;

import com.financemanager.server.common.ApiResponse;
import com.financemanager.server.dto.FinanceAuthRequest;
import com.financemanager.server.dto.FinanceAuthResponse;
import com.financemanager.server.entity.FinanceUser;
import com.financemanager.server.service.FinanceAuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance/auth")
public class FinanceAuthController {
    private final FinanceAuthService authService;

    public FinanceAuthController(FinanceAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<FinanceAuthResponse> register(@Valid @RequestBody FinanceAuthRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<FinanceAuthResponse> login(@Valid @RequestBody FinanceAuthRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<FinanceAuthResponse> me(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        FinanceUser user = authService.requireUser(authorization);
        return ApiResponse.ok(new FinanceAuthResponse(user.getId(), user.getUsername(), null));
    }
}
