package com.phungvanlong.trektoeic.account.service.impl;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.dto.request.ChangePasswordRequest;
import com.phungvanlong.trektoeic.account.dto.request.NotificationSettingRequest;
import com.phungvanlong.trektoeic.account.dto.request.UpdateProfileRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountSessionResponse;
import com.phungvanlong.trektoeic.account.dto.response.NotificationSettingResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountAuditLog;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserNotificationSetting;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.AuditStatus;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.mapper.AccountMapper;
import com.phungvanlong.trektoeic.account.repository.AccountAuditLogRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserNotificationSettingRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.account.service.AccountAuditLogService;
import com.phungvanlong.trektoeic.account.service.AccountService;
import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import com.phungvanlong.trektoeic.auth.repository.AccountSessionRepository;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.security.jwt.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final UserNotificationSettingRepository notificationSettingRepository;
    private final AccountSessionRepository accountSessionRepository;
    private final AccountAuditLogRepository auditLogRepository;
    private final AccountAuditLogService auditLogService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final TokenBlacklistService tokenBlacklistService;
    private final JwtTokenProvider tokenProvider;
    private final AccountMapper accountMapper;

    @Override
    @Transactional(readOnly = true)
    public AccountProfileResponse getProfile(Long accountId) {
        Account account = getAccountOrThrow(accountId);
        UserProfile userProfile = userProfileRepository.findById(accountId)
                .orElseGet(() -> UserProfile.builder()
                        .accountId(accountId)
                        .account(account)
                        .fullName("Người dùng")
                        .build());

        StudentProfile studentProfile = studentProfileRepository.findById(accountId).orElse(null);
        TeacherProfile teacherProfile = teacherProfileRepository.findById(accountId).orElse(null);

        return accountMapper.toAccountProfileResponse(account, userProfile, studentProfile, teacherProfile);
    }

    @Override
    @Transactional
    public AccountProfileResponse updateProfile(Long accountId, UpdateProfileRequest request, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);

        // Kiểm tra số điện thoại nếu thay đổi
        if (!Objects.equals(account.getPhoneNumber(), request.getPhoneNumber())) {
            if (accountRepository.existsByPhoneNumber(request.getPhoneNumber())) {
                throw new AppException(ErrorCode.PHONE_EXISTED);
            }
            account.setPhoneNumber(request.getPhoneNumber());
        }

        // Cập nhật thông tin UserProfile
        UserProfile userProfile = userProfileRepository.findById(accountId)
                .orElseGet(() -> UserProfile.builder().accountId(accountId).account(account).build());

        userProfile.setFullName(request.getFullName().trim());
        userProfile.setGender(request.getGender());
        userProfile.setDateOfBirth(request.getDateOfBirth());
        userProfile.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        userProfile.setBio(request.getBio() != null ? request.getBio().trim() : null);
        userProfile.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(userProfile);

        // Phân tách cập nhật theo Role
        StudentProfile studentProfile = null;
        TeacherProfile teacherProfile = null;

        RoleType currentRole = account.getRole().getRoleCode();

        if (currentRole == RoleType.STUDENT && request.getTargetScore() != null) {
            if (request.getTargetScore() % 5 != 0) {
                throw new AppException(ErrorCode.INVALID_KEY, "Mục tiêu điểm TOEIC phải chia hết cho 5");
            }
            studentProfile = studentProfileRepository.findById(accountId)
                    .orElseGet(() -> StudentProfile.builder().accountId(accountId).account(account).build());
            studentProfile.setTargetScore(request.getTargetScore());
            studentProfile.setUpdatedAt(LocalDateTime.now());
            studentProfileRepository.save(studentProfile);
        } else if (currentRole == RoleType.TEACHER) {
            teacherProfile = teacherProfileRepository.findById(accountId)
                    .orElseGet(() -> TeacherProfile.builder().accountId(accountId).account(account).build());
            if (request.getSpecialization() != null) {
                teacherProfile.setSpecialization(request.getSpecialization().trim());
            }
            if (request.getExperienceYears() != null) {
                teacherProfile.setExperienceYears(request.getExperienceYears());
            }
            if (request.getCertificateDetails() != null) {
                teacherProfile.setCertificateDetails(request.getCertificateDetails().trim());
            }
            teacherProfile.setUpdatedAt(LocalDateTime.now());
            teacherProfileRepository.save(teacherProfile);
        }

        account.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(account);

        auditLogService.log(account, AuditActionType.UPDATE_PROFILE, "Cập nhật thông tin hồ sơ cá nhân thành công", clientIp, userAgent, AuditStatus.SUCCESS);
        log.info("Updated profile for accountId={}", accountId);

        return accountMapper.toAccountProfileResponse(account, userProfile, studentProfile, teacherProfile);
    }

    @Override
    @Transactional
    public String uploadAvatar(Long accountId, MultipartFile file, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);
        UserProfile userProfile = userProfileRepository.findById(accountId)
                .orElseGet(() -> UserProfile.builder().accountId(accountId).account(account).fullName(account.getEmail()).build());

        String oldAvatarUrl = userProfile.getAvatarUrl();

        // Upload avatar mới lên MinIO
        String newAvatarUrl = fileStorageService.uploadFile("avatars", file);

        // Cập nhật đường dẫn avatar mới vào DB
        userProfile.setAvatarUrl(newAvatarUrl);
        userProfile.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(userProfile);

        // Xóa avatar cũ khỏi MinIO (nếu có)
        if (oldAvatarUrl != null && !oldAvatarUrl.isBlank()) {
            fileStorageService.deleteFile(oldAvatarUrl);
        }

        auditLogService.log(account, AuditActionType.UPDATE_AVATAR, "Tải lên ảnh đại diện mới thành công", clientIp, userAgent, AuditStatus.SUCCESS);
        log.info("Uploaded avatar for accountId={}, url={}", accountId, newAvatarUrl);

        return newAvatarUrl;
    }

    @Override
    @Transactional
    public void changePassword(Long accountId, ChangePasswordRequest request, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);

        // 1. So khớp mật khẩu hiện tại bằng BCrypt
        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPasswordHash())) {
            auditLogService.log(account, AuditActionType.CHANGE_PASSWORD, "Thất bại: Mật khẩu hiện tại không chính xác", clientIp, userAgent, AuditStatus.FAILED);
            throw new AppException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
        }

        // 2. Mật khẩu mới không được trùng với mật khẩu cũ
        if (passwordEncoder.matches(request.getNewPassword(), account.getPasswordHash())) {
            throw new AppException(ErrorCode.NEW_PASSWORD_SAME_AS_OLD);
        }

        // 3. Xác nhận mật khẩu mới phải khớp 100%
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new AppException(ErrorCode.PASSWORDS_DO_NOT_MATCH);
        }

        // 4. Băm mật khẩu mới bằng BCrypt và lưu DB
        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(account);

        List<AccountSession> activeSessions = accountSessionRepository.findByAccountIdAndIsRevokedFalse(accountId);
        for (AccountSession session : activeSessions) {
            session.setRevoked(true);
        }
        accountSessionRepository.saveAll(activeSessions);

        // 5. Ghi nhận Security Audit Log
        auditLogService.log(account, AuditActionType.CHANGE_PASSWORD, "Đổi mật khẩu tài khoản thành công", clientIp, userAgent, AuditStatus.SUCCESS);

        // 6. Gửi Email cảnh báo bảo mật tự động
        UserProfile profile = userProfileRepository.findById(accountId).orElse(null);
        String fullName = profile != null ? profile.getFullName() : "Người dùng";
        String changeTime = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy").format(LocalDateTime.now());
        String device = userAgent != null ? userAgent : "Trình duyệt Web";

        Locale locale = LocaleContextHolder.getLocale();
        emailService.sendPasswordChangedAlertEmail(account.getEmail(), fullName, changeTime, clientIp, device, locale);
        log.info("Successfully changed password and sent security email for accountId={}", accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountSessionResponse> getActiveSessions(Long accountId, String currentRefreshToken) {
        String currentHash = currentRefreshToken != null ? SecurityUtils.hashSha256(currentRefreshToken) : "";

        List<AccountSession> sessions = accountSessionRepository.findByAccountIdAndIsRevokedFalseOrderByLastActiveAtDesc(accountId);
        return sessions.stream()
                .map(session -> {
                    boolean isCurrent = session.getRefreshTokenHash().equals(currentHash);
                    return accountMapper.toSessionResponse(session, isCurrent);
                })
                .toList();
    }

    @Override
    @Transactional
    public void revokeSession(Long accountId, Long sessionId, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);
        AccountSession session = accountSessionRepository.findByIdAndAccountId(sessionId, accountId)
                .orElseThrow(() -> new AppException(ErrorCode.SESSION_NOT_FOUND));

        session.setRevoked(true);
        tokenBlacklistService.revokeSessionAccess(session.getId(), tokenProvider.getAccessTokenExpirationInMs());
        accountSessionRepository.save(session);

        auditLogService.log(account, AuditActionType.REVOKE_SESSION, "Thu hồi phiên làm việc trên thiết bị: " + session.getDeviceName(), clientIp, userAgent, AuditStatus.SUCCESS);
        log.info("Revoked session id={} for accountId={}", sessionId, accountId);
    }

    @Override
    @Transactional
    public void revokeOtherSessions(Long accountId, String currentRefreshToken, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);
        String currentHash = currentRefreshToken != null ? SecurityUtils.hashSha256(currentRefreshToken) : "";

        List<AccountSession> sessions = accountSessionRepository.findByAccountIdAndIsRevokedFalse(accountId);
        int revokedCount = 0;
        for (AccountSession session : sessions) {
            if (!session.getRefreshTokenHash().equals(currentHash)) {
                session.setRevoked(true);
                tokenBlacklistService.revokeSessionAccess(session.getId(), tokenProvider.getAccessTokenExpirationInMs());
                accountSessionRepository.save(session);
                revokedCount++;
            }
        }

        auditLogService.log(account, AuditActionType.REVOKE_SESSION, "Đăng xuất khỏi " + revokedCount + " thiết bị khác", clientIp, userAgent, AuditStatus.SUCCESS);
        log.info("Revoked {} other sessions for accountId={}", revokedCount, accountId);
    }

    @Override
    @Transactional
    public NotificationSettingResponse getNotificationSettings(Long accountId) {
        Account account = getAccountOrThrow(accountId);
        UserNotificationSetting setting = notificationSettingRepository.findById(accountId)
                .orElseGet(() -> {
                    UserNotificationSetting defaultSetting = UserNotificationSetting.builder()
                            .accountId(accountId)
                            .account(account)
                            .notifyScheduleEmail(true)
                            .notifyExamEmail(true)
                            .notifyMarketingEmail(false)
                            .notifyWebPush(true)
                            .updatedAt(LocalDateTime.now())
                            .build();
                    return notificationSettingRepository.save(defaultSetting);
                });

        return accountMapper.toNotificationSettingResponse(setting);
    }

    @Override
    @Transactional
    public NotificationSettingResponse updateNotificationSettings(Long accountId, NotificationSettingRequest request, String clientIp, String userAgent) {
        Account account = getAccountOrThrow(accountId);
        UserNotificationSetting setting = notificationSettingRepository.findById(accountId)
                .orElseGet(() -> UserNotificationSetting.builder().accountId(accountId).account(account).build());

        setting.setNotifyScheduleEmail(request.isNotifyScheduleEmail());
        setting.setNotifyExamEmail(request.isNotifyExamEmail());
        setting.setNotifyMarketingEmail(request.isNotifyMarketingEmail());
        setting.setNotifyWebPush(request.isNotifyWebPush());
        setting.setUpdatedAt(LocalDateTime.now());

        notificationSettingRepository.save(setting);

        auditLogService.log(account, AuditActionType.UPDATE_NOTIFICATION_SETTING, "Cập nhật cấu hình nhận thông báo", clientIp, userAgent, AuditStatus.SUCCESS);
        log.info("Updated notification settings for accountId={}", accountId);

        return accountMapper.toNotificationSettingResponse(setting);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AccountAuditLogResponse> getAuditLogs(Long accountId, AuditActionType actionType, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Specification<AccountAuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("account").get("id"), accountId));

            if (actionType != null) {
                predicates.add(cb.equal(root.get("actionType"), actionType));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate.atStartOfDay()));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate.atTime(LocalTime.MAX)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<AccountAuditLog> pageResult = auditLogRepository.findAll(spec, pageable);

        List<AccountAuditLogResponse> items = pageResult.getContent().stream()
                .map(accountMapper::toAuditLogResponse)
                .toList();

        return PageResponse.<AccountAuditLogResponse>builder()
                .content(items)
                .pageNumber(pageResult.getNumber())
                .pageSize(pageResult.getSize())
                .totalElements(pageResult.getTotalElements())
                .totalPages(pageResult.getTotalPages())
                .isLast(pageResult.isLast())
                .build();
    }

    private Account getAccountOrThrow(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}

