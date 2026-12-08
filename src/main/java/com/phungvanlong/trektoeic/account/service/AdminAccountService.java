package com.phungvanlong.trektoeic.account.service;

import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateRoleRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateStatusRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountItemResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountStatsResponse;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateAccountRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminCreateAccountRequest;
import org.springframework.web.multipart.MultipartFile;

public interface AdminAccountService {

    PageResponse<AdminAccountItemResponse> getAccounts(String keyword, RoleType role, AccountStatus status, Pageable pageable);

    AdminAccountStatsResponse getAccountStats();

    AccountProfileResponse createAccount(AdminCreateAccountRequest request, Long adminId, String clientIp, String userAgent);

    AccountProfileResponse getAccountDetail(Long accountId);

    void updateAccountStatus(Long accountId, AdminUpdateStatusRequest request, Long adminId, String clientIp, String userAgent);

    void updateAccountRole(Long accountId, AdminUpdateRoleRequest request, Long adminId, String clientIp, String userAgent);

    AccountProfileResponse updateAccount(Long accountId, AdminUpdateAccountRequest request, Long adminId, String clientIp, String userAgent);

    String uploadAccountAvatar(Long accountId, MultipartFile file, Long adminId, String clientIp, String userAgent);

    PageResponse<AccountAuditLogResponse> getAllAuditLogs(AuditActionType actionType, LocalDate startDate, LocalDate endDate, Pageable pageable);
}

