package com.phungvanlong.trektoeic.auth.service;

import com.phungvanlong.trektoeic.auth.dto.request.*;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;

/**
 * Core authentication service handling registration, verification, login,
 * refresh token rotation, logout blacklist, and password recovery.
 */
public interface AuthService {

    RegisterResponse register(RegisterRequest request, String clientIp);

    void verifyOtp(VerifyOtpRequest request);

    void resendOtp(ResendOtpRequest request);

    AuthResponse login(LoginRequest request, String clientIp, String userAgent);

    AuthResponse refreshToken(RefreshTokenRequest request, String clientIp, String userAgent);

    void logout(String accessToken, String refreshToken);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    UserInfoResponse getCurrentUser(Long accountId);
}

