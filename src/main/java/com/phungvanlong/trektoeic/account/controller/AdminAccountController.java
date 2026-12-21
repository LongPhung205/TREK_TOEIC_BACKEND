package com.phungvanlong.trektoeic.account.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateAccountRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminCreateAccountRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateRoleRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateStatusRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountItemResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountStatsResponse;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.service.AdminAccountService;
import com.phungvanlong.trektoeic.common.constant.PaginationConstants;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.util.IpUtils;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Slf4j
@RestController
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Account Management", description = "Các API Quản trị tài khoản toàn hệ thống (Dành riêng cho ADMIN)")
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @GetMapping
    @Operation(summary = "Danh sách tài khoản hệ thống (TK05)", description = "Tìm kiếm theo họ tên/email/sđt, lọc theo vai trò và trạng thái hoạt động")
    public ResponseEntity<ApiResponse<PageResponse<AdminAccountItemResponse>>> getAccounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) RoleType role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_NUMBER) int page,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_SIZE) int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, PaginationConstants.DEFAULT_SORT_BY));
        PageResponse<AdminAccountItemResponse> response = adminAccountService.getAccounts(keyword, role, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/stats")
    @Operation(summary = "Thống kê tài khoản theo vai trò và trạng thái")
    public ResponseEntity<ApiResponse<AdminAccountStatsResponse>> getAccountStats() {
        return ResponseEntity.ok(ApiResponse.success(adminAccountService.getAccountStats()));
    }

    @PostMapping
    @Operation(summary = "Tạo tài khoản mới bằng quyền quản trị")
    public ResponseEntity<ApiResponse<AccountProfileResponse>> createAccount(
            @Valid @RequestBody AdminCreateAccountRequest request,
            HttpServletRequest servletRequest
    ) {
        AccountProfileResponse response = adminAccountService.createAccount(
                request,
                SecurityUtils.getCurrentUserId(),
                IpUtils.getClientIp(servletRequest),
                IpUtils.getUserAgent(servletRequest)
        );
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Xem chi tiết tài khoản (TK05)", description = "Xem toàn bộ hồ sơ, vai trò, lịch sử đăng nhập của một tài khoản cụ thể")
    public ResponseEntity<ApiResponse<AccountProfileResponse>> getAccountDetail(@PathVariable Long accountId) {
        AccountProfileResponse response = adminAccountService.getAccountDetail(accountId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/{accountId}/status")
    @Operation(summary = "Cập nhật trạng thái tài khoản (TK05)", description = "Khóa (BANNED) hoặc Kích hoạt mở khóa (ACTIVE) tài khoản")
    public ResponseEntity<ApiResponse<Void>> updateAccountStatus(
            @PathVariable Long accountId,
            @Valid @RequestBody AdminUpdateStatusRequest request,
            HttpServletRequest servletRequest
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        adminAccountService.updateAccountStatus(accountId, request, adminId, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.update_status_success"), null));
    }

    @PatchMapping("/{accountId}/role")
    @Operation(summary = "Phân bổ / Thay đổi vai trò tài khoản (TK05)", description = "Chuyển đổi quyền hạn giữa USER, STUDENT, TEACHER và ADMIN")
    public ResponseEntity<ApiResponse<Void>> updateAccountRole(
            @PathVariable Long accountId,
            @Valid @RequestBody AdminUpdateRoleRequest request,
            HttpServletRequest servletRequest
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        adminAccountService.updateAccountRole(accountId, request, adminId, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.update_role_success"), null));
    }

    @PutMapping("/{accountId}")
    @Operation(summary = "Chỉnh sửa thông tin tài khoản toàn diện (TK05)", description = "Cập nhật hồ sơ, bảo mật, vai trò và thông tin học viên/giảng viên bởi Quản trị viên")
    public ResponseEntity<ApiResponse<AccountProfileResponse>> updateAccount(
            @PathVariable Long accountId,
            @Valid @RequestBody AdminUpdateAccountRequest request,
            HttpServletRequest servletRequest
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        AccountProfileResponse response = adminAccountService.updateAccount(accountId, request, adminId, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.update_account_success"), response));
    }

    @PostMapping(value = "/{accountId}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải lên ảnh đại diện cho tài khoản bởi Admin (TK05)", description = "Upload ảnh JPG/PNG/WEBP lên MinIO Object Storage cho tài khoản cụ thể")
    public ResponseEntity<ApiResponse<String>> uploadAccountAvatar(
            @PathVariable Long accountId,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest servletRequest
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        String clientIp = IpUtils.getClientIp(servletRequest);
        String userAgent = IpUtils.getUserAgent(servletRequest);

        String avatarUrl = adminAccountService.uploadAccountAvatar(accountId, file, adminId, clientIp, userAgent);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("account.upload_avatar_success"), avatarUrl));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Tra cứu nhật ký an ninh toàn hệ thống (TK05)", description = "Xem và kiểm toán toàn bộ nhật ký sự kiện bảo mật của tất cả người dùng")
    public ResponseEntity<ApiResponse<PageResponse<AccountAuditLogResponse>>> getAllAuditLogs(
            @RequestParam(required = false) AuditActionType actionType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_NUMBER) int page,
            @RequestParam(defaultValue = PaginationConstants.DEFAULT_PAGE_SIZE_ADMIN) int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, PaginationConstants.DEFAULT_SORT_BY));
        PageResponse<AccountAuditLogResponse> response = adminAccountService.getAllAuditLogs(actionType, startDate, endDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
