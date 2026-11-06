package com.phungvanlong.trektoeic.account.service;

import com.phungvanlong.trektoeic.account.dto.request.ChangePasswordRequest;
import com.phungvanlong.trektoeic.account.dto.request.NotificationSettingRequest;
import com.phungvanlong.trektoeic.account.dto.request.UpdateProfileRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountSessionResponse;
import com.phungvanlong.trektoeic.account.dto.response.NotificationSettingResponse;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface AccountService {

    AccountProfileResponse getProfile(Long accountId);

    AccountProfileResponse updateProfile(Long accountId, UpdateProfileRequest request, String clientIp, String userAgent);

    String uploadAvatar(Long accountId, MultipartFile file, String clientIp, String userAgent);

    void changePassword(Long accountId, ChangePasswordRequest request, String clientIp, String userAgent);

    List<AccountSessionResponse> getActiveSessions(Long accountId, String currentRefreshToken);

    void revokeSession(Long accountId, Long sessionId, String clientIp, String userAgent);

    void revokeOtherSessions(Long accountId, String currentRefreshToken, String clientIp, String userAgent);

    NotificationSettingResponse getNotificationSettings(Long accountId);

    NotificationSettingResponse updateNotificationSettings(Long accountId, NotificationSettingRequest request, String clientIp, String userAgent);

    PageResponse<AccountAuditLogResponse> getAuditLogs(Long accountId, AuditActionType actionType, LocalDate startDate, LocalDate endDate, Pageable pageable);
}
