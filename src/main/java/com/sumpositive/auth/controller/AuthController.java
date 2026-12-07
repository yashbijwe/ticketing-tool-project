package com.sumpositive.auth.controller;

import com.sumpositive.auth.dto.request.ChangePasswordRequest;
import com.sumpositive.auth.dto.request.ForgotPasswordRequest;
import com.sumpositive.auth.dto.request.LoginRequest;
import com.sumpositive.auth.dto.request.ResetPasswordRequest;
import com.sumpositive.auth.dto.response.AuthResponse;
import com.sumpositive.auth.dto.response.ForgotPasswordResponse;
import com.sumpositive.auth.service.AuthService;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, session resolution, and stateless password recovery endpoints")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password to receive a JWT Bearer token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Retrieve current authenticated user's session, role, and permissions")
    public ResponseEntity<ApiResponse<AuthResponse>> getCurrentSession() {
        return ResponseEntity.ok(ApiResponse.success(authService.getCurrentSession()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a stateless single-use password reset token for an active user account")
    public ResponseEntity<ApiResponse<ForgotPasswordResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authService.forgotPassword(request)));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using a valid password reset token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password has been reset successfully", null));
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Change password for the currently authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully", null));
    }
}