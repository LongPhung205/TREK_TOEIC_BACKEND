package com.phungvanlong.trektoeic.account.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.account.dto.request.ChangePasswordRequest;
import com.phungvanlong.trektoeic.account.dto.request.NotificationSettingRequest;
import com.phungvanlong.trektoeic.account.dto.request.UpdateProfileRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountSessionResponse;
import com.phungvanlong.trektoeic.account.dto.response.NotificationSettingResponse;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.service.AccountService;
import com.phungvanlong.trektoeic.auth.cookie.AuthCookieFactory;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.common.constant.PaginationConstants;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.util.IpUtils;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/accounts/me")
@RequiredArgsConstructor
@Tag(name = "Account Management", description = "Các API Quản lý tài khoản cá nhân & Hồ sơ (TK01 - TK04)")
public class AccountController {

    private final AccountService accountService;
    private final TokenBlacklistService tokenBlacklistService;

    @Value("${auth.cookie.secure:false}")
    private boolean authCookieSecure;

    @GetMapping("/profile")
    @Operation(summary = "Xem hồ sơ cá nhân (TK01)", description = "Lấy toàn bộ thông tin tài khoản, hồ sơ cá nhân và hồ sơ theo vai trò")
    public ResponseEntity<ApiResponse<AccountProfileResponse>> getProfile() {
        Long accountId = SecurityUtils.getCurrentUserId();
        AccountProfileResponse response = accountService.getProfile(accountId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/profile")
    @Operation(summary = "Cập nhật hồ sơ cá nhân (TK01)", description = "Cập nhật họ tên, SĐT, giới tính, ngày sinh, địa chỉ, bio và mục tiêu học tập")
    public ResponseEntity<ApiResponse<AccountProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            HttpServletRequest servletRequest) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        AccountProfileResponse response = accountService.updateProfile(accountId, request, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.update_profile_success"), response));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải lên ảnh đại diện mới (TK01)", description = "Tải ảnh JPG/PNG/WEBP tối đa 5MB lên MinIO Object Storage")
    public ResponseEntity<ApiResponse<String>> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest servletRequest) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        String avatarUrl = accountService.uploadAvatar(accountId, file, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.upload_avatar_success"), avatarUrl));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Đổi mật khẩu tài khoản (TK02)", description = "Kiểm tra mật khẩu cũ, băm BCrypt mật khẩu mới, gửi email cảnh báo bảo mật")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        accountService.changePassword(accountId, request, clientIp, userAgent);
        try {
            tokenBlacklistService.incrementAccountAccessTokenVersion(accountId);
        } finally {
            servletResponse.addHeader("Set-Cookie", AuthCookieFactory.expire(AuthCookieFactory.ACCESS_COOKIE, authCookieSecure).toString());
            servletResponse.addHeader("Set-Cookie", AuthCookieFactory.expire(AuthCookieFactory.REFRESH_COOKIE, authCookieSecure).toString());
        }
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.change_password_success"), null));
    }

    @GetMapping("/sessions")
    @Operation(summary = "Danh sách phiên thiết bị đang hoạt động (TK02)", description = "Lấy danh sách các thiết bị và phiên đăng nhập của tài khoản")
    public ResponseEntity<ApiResponse<List<AccountSessionResponse>>> getActiveSessions(
            @CookieValue(name = AuthCookieFactory.REFRESH_COOKIE, required = false) String refreshToken) {
        Long accountId = SecurityUtils.getCurrentUserId();
        List<AccountSessionResponse> sessions = accountService.getActiveSessions(accountId, refreshToken);
        return ResponseEntity.ok(ApiResponse.success(sessions));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Đăng xuất khỏi thiết bị chỉ định (TK02)", description = "Thu hồi phiên làm việc trên thiết bị cụ thể")
    public ResponseEntity<ApiResponse<Void>> revokeSession(
            @PathVariable Long sessionId,
            HttpServletRequest servletRequest) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        accountService.revokeSession(accountId, sessionId, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.revoke_session_success"), null));
    }

    @DeleteMapping("/sessions/other")
    @Operation(summary = "Đăng xuất khỏi tất cả thiết bị khác (TK02)", description = "Thu hồi toàn bộ phiên đăng nhập ngoại trừ phiên hiện tại")
    public ResponseEntity<ApiResponse<Void>> revokeOtherSessions(
            @CookieValue(name = AuthCookieFactory.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest servletRequest) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        accountService.revokeOtherSessions(accountId, refreshToken, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.logout_all_sessions_success"), null));
    }

    @GetMapping("/notification-settings")
    @Operation(summary = "Lấy cấu hình nhận thông báo (TK03)", description = "Xem tùy chọn thông báo qua email và web push")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> getNotificationSettings() {
        Long accountId = SecurityUtils.getCurrentUserId();
        NotificationSettingResponse response = accountService.getNotificationSettings(accountId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/notification-settings")
    @Operation(summary = "Cập nhật cấu hình nhận thông báo (TK03)", description = "Bật/tắt các kênh nhận thông báo lịch học, điểm thi, ưu đãi")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> updateNotificationSettings(
            @Valid @RequestBody NotificationSettingRequest request,
            HttpServletRequest servletRequest) {
        Long accountId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        NotificationSettingResponse response = accountService.updateNotificationSettings(accountId, request, clientIp,
                userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.update_notification_success"), response));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Tra cứu nhật ký bảo mật cá nhân (TK04)", description = "Xem lịch sử đăng nhập, đổi mật khẩu, cập nhật hồ sơ cá nhân")
    public ResponseEntity<ApiResponse<PageResponse<AccountAuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) AuditActionType actionType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_NUMBER) int page,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_SIZE) int size) {
        Long accountId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, PaginationConstants.DEFAULT_SORT_BY));
        PageResponse<AccountAuditLogResponse> response = accountService.getAuditLogs(accountId, actionType, startDate,
                endDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
