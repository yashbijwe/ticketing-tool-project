package com.sumpositive.auth.service;

import com.sumpositive.auth.dto.request.ChangePasswordRequest;
import com.sumpositive.auth.dto.request.ForgotPasswordRequest;
import com.sumpositive.auth.dto.request.LoginRequest;
import com.sumpositive.auth.dto.request.ResetPasswordRequest;
import com.sumpositive.auth.dto.response.AuthResponse;
import com.sumpositive.auth.dto.response.ForgotPasswordResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse getCurrentSession();

    ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(ChangePasswordRequest request);
}