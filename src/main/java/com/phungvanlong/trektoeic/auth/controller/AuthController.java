package com.phungvanlong.trektoeic.auth.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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
import com.phungvanlong.trektoeic.auth.dto.response.GoogleClientConfigResponse;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import com.phungvanlong.trektoeic.auth.service.AuthService;
import com.phungvanlong.trektoeic.auth.cookie.AuthCookieFactory;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.beans.factory.annotation.Value;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Các API xác thực: Đăng ký, OTP, Đăng nhập, Quên mật khẩu, Refresh token và Logout")
public class AuthController {

    private final AuthService authService;

    @Value("${google.oauth.client-id:}")
    private String googleClientId;

    @GetMapping("/google/config")
    @Operation(summary = "Get the public Google Identity Services client ID")
    public ResponseEntity<ApiResponse<GoogleClientConfigResponse>> googleConfig() {
        return ResponseEntity.ok(ApiResponse.success(new GoogleClientConfigResponse(googleClientId)));
    }

    @PostMapping("/google")
    @Operation(summary = "Sign in with a verified Google ID token")
    public ResponseEntity<ApiResponse<GoogleLoginResult>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        GoogleLoginResult result = authService.loginWithGoogle(request, extractClientIp(servletRequest),
                servletRequest.getHeader("User-Agent"), servletResponse);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/google/link/verify")
    @Operation(summary = "Verify the email OTP to link an existing account with Google")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyGoogleLink(
            @Valid @RequestBody GoogleLinkVerificationRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        AuthResponse result = authService.verifyGoogleLink(request, extractClientIp(servletRequest),
                servletRequest.getHeader("User-Agent"), servletResponse);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.login_success"), result));
    }

    @GetMapping("/csrf")
    @Operation(summary = "Lấy CSRF token cho ứng dụng web")
    public ResponseEntity<ApiResponse<String>> csrfToken(CsrfToken csrfToken) {
        return ResponseEntity.ok(ApiResponse.success(csrfToken.getToken()));
    }

    @PostMapping("/register")
    @Operation(summary = "Đăng ký tài khoản (XT01)", description = "Kiểm tra hợp lệ, lưu thông tin tạm thời và gửi OTP qua email")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest
    ) {
        String clientIp = extractClientIp(servletRequest);
        RegisterResponse response = authService.register(request, clientIp);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.register_success"), response));
    }

    @PostMapping("/verify-otp")
    @Operation(summary = "Xác thực mã OTP (XT02)", description = "Xác thực OTP từ email và chính thức tạo tài khoản trong hệ thống")
    public ResponseEntity<ApiResponse<Void>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        authService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.verify_otp_success"), null));
    }

    @PostMapping("/resend-otp")
    @Operation(summary = "Gửi lại mã OTP (XT02)", description = "Gửi lại mã OTP qua email (giới hạn cooldown tối thiểu 60 giây)")
    public ResponseEntity<ApiResponse<Void>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        authService.resendOtp(request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.resend_otp_success"), null));
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập (XT03)", description = "Đăng nhập bằng Email/SĐT và mật khẩu, trả về Access Token + Refresh Token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        String clientIp = extractClientIp(servletRequest);
        String userAgent = servletRequest.getHeader("User-Agent");
        AuthResponse response = authService.login(request, clientIp, userAgent, servletResponse);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.login_success"), response));
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Cấp lại Access Token mới", description = "Xác thực Refresh Token, xoay vòng token cũ và cấp cặp token mới")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @CookieValue(name = AuthCookieFactory.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        if (!StringUtils.hasText(refreshToken)) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        String clientIp = extractClientIp(servletRequest);
        String userAgent = servletRequest.getHeader("User-Agent");
        AuthResponse response = authService.refreshToken(
                RefreshTokenRequest.builder().refreshToken(refreshToken).build(), clientIp, userAgent, servletResponse);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.refresh_token_success"), response));
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất", description = "Đưa Access Token vào Redis Blacklist và hủy Refresh Token")
    public ResponseEntity<ApiResponse<Void>> logout(
            @CookieValue(name = AuthCookieFactory.ACCESS_COOKIE, required = false) String accessToken,
            @CookieValue(name = AuthCookieFactory.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse servletResponse
    ) {
        authService.logout(accessToken, refreshToken, servletResponse);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.logout_success"), null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Quên mật khẩu (XT05)", description = "Tạo token khôi phục 15 phút và gửi liên kết đặt lại mật khẩu qua email")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.forgot_password_success"), null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu mới (XT06)", description = "Xác thực token và cập nhật mật khẩu mới cho tài khoản")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("auth.reset_password_success"), null));
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản hiện tại", description = "Yêu cầu Bearer Access Token trong header Authorization")
    public ResponseEntity<ApiResponse<UserInfoResponse>> getCurrentUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        UserInfoResponse userInfo = authService.getCurrentUser(userId);
        return ResponseEntity.ok(ApiResponse.success(userInfo));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xfHeader)) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
