package com.phungvanlong.trektoeic.auth.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.auth.dto.request.ForgotPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.GoogleLinkVerificationRequest;
import com.phungvanlong.trektoeic.auth.dto.request.GoogleLoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.LoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RefreshTokenRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterRequest;
import com.phungvanlong.trektoeic.auth.dto.request.ResendOtpRequest;
import com.phungvanlong.trektoeic.auth.dto.request.ResetPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.VerifyOtpRequest;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Core authentication service handling registration, verification, login,
 * refresh token rotation, logout blacklist, and password recovery.
 */
public interface AuthService {

    RegisterResponse register(RegisterRequest request, String clientIp);

    void verifyOtp(VerifyOtpRequest request);

    void resendOtp(ResendOtpRequest request);

    AuthResponse login(LoginRequest request, String clientIp, String userAgent, HttpServletResponse servletResponse);

    GoogleLoginResult loginWithGoogle(GoogleLoginRequest request, String clientIp, String userAgent, HttpServletResponse response);

    AuthResponse verifyGoogleLink(GoogleLinkVerificationRequest request, String clientIp, String userAgent, HttpServletResponse response);

    AuthResponse issueSessionTokens(Account account, boolean rememberMe,
                                    String clientIp, String userAgent, HttpServletResponse response);

    AuthResponse refreshToken(RefreshTokenRequest request, String clientIp, String userAgent, HttpServletResponse servletResponse);

    void logout(String accessToken, String refreshToken, HttpServletResponse servletResponse);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    UserInfoResponse getCurrentUser(Long accountId);
}
