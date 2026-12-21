package com.phungvanlong.trektoeic.account.service.impl;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateAccountRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminCreateAccountRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateRoleRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateStatusRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountItemResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountStatsResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountAuditLog;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.AuditStatus;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.mapper.AccountMapper;
import com.phungvanlong.trektoeic.account.repository.AccountAuditLogRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.RoleRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.account.service.AccountAuditLogService;
import com.phungvanlong.trektoeic.account.service.AdminAccountService;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import lombok.extern.slf4j.Slf4j;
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
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAccountServiceImpl implements AdminAccountService {

    private final AccountRepository accountRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository userProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final AccountAuditLogRepository auditLogRepository;
    private final AccountAuditLogService auditLogService;
    private final AccountMapper accountMapper;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminAccountItemResponse> getAccounts(String keyword, RoleType role, AccountStatus status, Pageable pageable) {
        Specification<Account> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (role != null) {
                predicates.add(cb.equal(root.get("role").get("roleCode"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("statusAccount"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String likePattern = "%" + keyword.trim().toLowerCase() + "%";
                Join<Account, UserProfile> userProfileJoin = root.join("userProfile", JoinType.LEFT);
                Predicate emailPredicate = cb.like(cb.lower(root.get("email")), likePattern);
                Predicate phonePredicate = cb.like(cb.lower(root.get("phoneNumber")), likePattern);
                Predicate namePredicate = cb.like(cb.lower(userProfileJoin.get("fullName")), likePattern);
                predicates.add(cb.or(emailPredicate, phonePredicate, namePredicate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Account> pageResult = accountRepository.findAll(spec, pageable);

        List<AdminAccountItemResponse> items = pageResult.getContent().stream()
                .map(acc -> {
                    UserProfile profile = userProfileRepository.findById(acc.getId()).orElse(null);
                    return accountMapper.toAdminAccountItemResponse(acc, profile);
                })
                .toList();

        return PageResponse.<AdminAccountItemResponse>builder()
                .content(items)
                .pageNumber(pageResult.getNumber())
                .pageSize(pageResult.getSize())
                .totalElements(pageResult.getTotalElements())
                .totalPages(pageResult.getTotalPages())
                .isLast(pageResult.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminAccountStatsResponse getAccountStats() {
        return AdminAccountStatsResponse.builder()
                .totalAccounts(accountRepository.countByIsDeletedFalse())
                .totalStudents(accountRepository.countByRoleRoleCodeAndIsDeletedFalse(RoleType.STUDENT))
                .totalTeachers(accountRepository.countByRoleRoleCodeAndIsDeletedFalse(RoleType.TEACHER))
                .totalAdmins(accountRepository.countByRoleRoleCodeAndIsDeletedFalse(RoleType.ADMIN))
                .totalBanned(accountRepository.countByStatusAccountAndIsDeletedFalse(AccountStatus.BANNED))
                .build();
    }

    @Override
    @Transactional
    public AccountProfileResponse createAccount(AdminCreateAccountRequest request, Long adminId, String clientIp, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();
        String phoneNumber = request.getPhoneNumber().trim();
        if (accountRepository.existsByEmail(email)) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }
        if (accountRepository.existsByPhoneNumber(phoneNumber)) {
            throw new AppException(ErrorCode.PHONE_EXISTED);
        }

        Account adminAccount = accountRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Role role = roleRepository.findByRoleCode(request.getRole())
                .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Role not found"));
        Account account = Account.builder()
                .email(email)
                .phoneNumber(phoneNumber)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .statusAccount(request.getStatusAccount())
                .registrationIp(clientIp)
                .failedAttempts(0)
                .build();
        Account savedAccount = accountRepository.save(account);

        UserProfile profile = UserProfile.builder()
                .account(savedAccount)
                .fullName(request.getFullName().trim())
                .gender(request.getGender())
                .dateOfBirth(request.getDateOfBirth())
                .build();
        userProfileRepository.save(profile);

        StudentProfile studentProfile = null;
        if (request.getRole() == RoleType.STUDENT) {
            studentProfile = StudentProfile.builder()
                    .account(savedAccount)
                    .targetScore(request.getTargetScore())
                    .build();
            studentProfileRepository.save(studentProfile);
        }

        TeacherProfile teacherProfile = null;
        if (request.getRole() == RoleType.TEACHER) {
            boolean generatedCode = request.getTeacherCode() == null || request.getTeacherCode().isBlank();
            String teacherCode = generatedCode
                    ? "GV" + String.format("%04d", savedAccount.getId())
                    : request.getTeacherCode().trim();
            if (generatedCode) {
                String baseCode = teacherCode;
                int suffix = 2;
                while (teacherProfileRepository.existsByTeacherCode(teacherCode)) {
                    teacherCode = baseCode + "-" + suffix++;
                }
            } else if (teacherProfileRepository.existsByTeacherCode(teacherCode)) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Mã giảng viên đã được sử dụng.");
            }
            teacherProfile = TeacherProfile.builder()
                    .account(savedAccount)
                    .teacherCode(teacherCode)
                    .specialization(request.getSpecialization())
                    .toeicScore(request.getToeicScore())
                    .experienceYears(request.getExperienceYears())
                    .certificateDetails(request.getCertificateDetails())
                    .build();
            teacherProfileRepository.save(teacherProfile);
        }

        String description = String.format("Admin id=%d created account id=%d (Email: %s, Role: %s)",
                adminId, savedAccount.getId(), email, request.getRole());
        auditLogService.log(savedAccount, AuditActionType.ADMIN_CREATE_ACCOUNT, description, clientIp, userAgent, AuditStatus.SUCCESS);
        auditLogService.log(adminAccount, AuditActionType.ADMIN_CREATE_ACCOUNT, description, clientIp, userAgent, AuditStatus.SUCCESS);
        return accountMapper.toAccountProfileResponse(savedAccount, profile, studentProfile, teacherProfile);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountProfileResponse getAccountDetail(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        UserProfile profile = userProfileRepository.findById(accountId).orElse(null);
        StudentProfile studentProfile = studentProfileRepository.findById(accountId).orElse(null);
        TeacherProfile teacherProfile = teacherProfileRepository.findById(accountId).orElse(null);

        return accountMapper.toAccountProfileResponse(account, profile, studentProfile, teacherProfile);
    }

    @Override
    @Transactional
    public void updateAccountStatus(Long accountId, AdminUpdateStatusRequest request, Long adminId, String clientIp, String userAgent) {
        Account targetAccount = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Account adminAccount = accountRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        AccountStatus oldStatus = targetAccount.getStatusAccount();
        targetAccount.setStatusAccount(request.getStatus());
        if (request.getStatus() == AccountStatus.ACTIVE) {
            targetAccount.setLockUntil(null);
            targetAccount.setFailedAttempts(0);
        }
        targetAccount.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(targetAccount);

        AuditActionType actionType = request.getStatus() == AccountStatus.BANNED
                ? AuditActionType.ADMIN_LOCK_ACCOUNT
                : AuditActionType.ADMIN_UNLOCK_ACCOUNT;

        String description = String.format("Admin id=%d đổi trạng thái tài khoản id=%d từ %s sang %s. Lý do: %s",
                adminId, accountId, oldStatus, request.getStatus(), request.getReason() != null ? request.getReason() : "Không ghi rõ");

        auditLogService.log(targetAccount, actionType, description, clientIp, userAgent, AuditStatus.SUCCESS);
        auditLogService.log(adminAccount, actionType, description, clientIp, userAgent, AuditStatus.SUCCESS);

        log.info("Admin id={} updated status for accountId={} to {}", adminId, accountId, request.getStatus());
    }

    @Override
    @Transactional
    public void updateAccountRole(Long accountId, AdminUpdateRoleRequest request, Long adminId, String clientIp, String userAgent) {
        Account targetAccount = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Account adminAccount = accountRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        Role newRole = roleRepository.findByRoleCode(request.getRole())
                .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không tìm thấy vai trò"));

        RoleType oldRole = targetAccount.getRole().getRoleCode();
        targetAccount.setRole(newRole);
        targetAccount.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(targetAccount);

        // Khởi tạo profile tương ứng nếu chưa có
        if (request.getRole() == RoleType.STUDENT && !studentProfileRepository.existsById(accountId)) {
            StudentProfile studentProfile = StudentProfile.builder().accountId(accountId).account(targetAccount).build();
            studentProfileRepository.save(studentProfile);
        } else if (request.getRole() == RoleType.TEACHER && !teacherProfileRepository.existsById(accountId)) {
            String teacherCode = "GV" + String.format("%04d", accountId);
            TeacherProfile teacherProfile = TeacherProfile.builder()
                    .accountId(accountId)
                    .account(targetAccount)
                    .teacherCode(teacherCode)
                    .build();
            teacherProfileRepository.save(teacherProfile);
        }

        String description = String.format("Admin id=%d đổi vai trò tài khoản id=%d từ %s sang %s", adminId, accountId, oldRole, request.getRole());
        auditLogService.log(targetAccount, AuditActionType.ADMIN_CHANGE_ROLE, description, clientIp, userAgent, AuditStatus.SUCCESS);
        auditLogService.log(adminAccount, AuditActionType.ADMIN_CHANGE_ROLE, description, clientIp, userAgent, AuditStatus.SUCCESS);

        log.info("Admin id={} changed role for accountId={} to {}", adminId, accountId, request.getRole());
    }

    @Override
    @Transactional
    public AccountProfileResponse updateAccount(Long accountId, AdminUpdateAccountRequest request, Long adminId, String clientIp, String userAgent) {
        Account targetAccount = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Account adminAccount = accountRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // 1. Kiểm tra Email duy nhất nếu thay đổi
        if (!targetAccount.getEmail().equalsIgnoreCase(request.getEmail().trim())) {
            accountRepository.findByEmail(request.getEmail().trim()).ifPresent(acc -> {
                if (!acc.getId().equals(accountId)) {
                    throw new AppException(ErrorCode.EMAIL_EXISTED);
                }
            });
            targetAccount.setEmail(request.getEmail().trim());
        }

        // 2. Kiểm tra Số điện thoại duy nhất nếu thay đổi
        if (!targetAccount.getPhoneNumber().equals(request.getPhoneNumber().trim())) {
            accountRepository.findByPhoneNumber(request.getPhoneNumber().trim()).ifPresent(acc -> {
                if (!acc.getId().equals(accountId)) {
                    throw new AppException(ErrorCode.PHONE_EXISTED);
                }
            });
            targetAccount.setPhoneNumber(request.getPhoneNumber().trim());
        }

        // 3. Mật khẩu mới (nếu có nhập)
        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            targetAccount.setPasswordHash(passwordEncoder.encode(request.getNewPassword().trim()));
        }

        // 4. Trạng thái tài khoản
        AccountStatus oldStatus = targetAccount.getStatusAccount();
        targetAccount.setStatusAccount(request.getStatusAccount());
        if (request.getStatusAccount() == AccountStatus.ACTIVE && oldStatus == AccountStatus.BANNED) {
            targetAccount.setLockUntil(null);
            targetAccount.setFailedAttempts(0);
        }

        // 5. Vai trò tài khoản (Role)
        RoleType oldRole = targetAccount.getRole().getRoleCode();
        if (oldRole != request.getRole()) {
            Role newRole = roleRepository.findByRoleCode(request.getRole())
                    .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không tìm thấy vai trò"));
            targetAccount.setRole(newRole);
        }

        targetAccount.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(targetAccount);

        // 6. Cập nhật hồ sơ cá nhân (UserProfile)
        UserProfile profile = userProfileRepository.findById(accountId).orElseGet(() ->
                UserProfile.builder()
                        .accountId(accountId)
                        .account(targetAccount)
                        .build()
        );
        profile.setFullName(request.getFullName().trim());
        profile.setGender(request.getGender());
        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setAddress(request.getAddress());
        profile.setBio(request.getBio());
        if (request.getAvatarUrl() != null) {
            profile.setAvatarUrl(request.getAvatarUrl().isBlank() ? null : request.getAvatarUrl().trim());
        }
        profile.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(profile);

        // 7. Cập nhật hồ sơ chuyên biệt theo vai trò
        StudentProfile studentProfile = null;
        if (request.getRole() == RoleType.STUDENT) {
            studentProfile = studentProfileRepository.findById(accountId).orElseGet(() ->
                    StudentProfile.builder()
                            .accountId(accountId)
                            .account(targetAccount)
                            .build()
            );
            studentProfile.setTargetScore(request.getTargetScore());
            studentProfile.setPlacementScore(request.getPlacementScore());
            studentProfile.setUpdatedAt(LocalDateTime.now());
            studentProfileRepository.save(studentProfile);
        } else {
            studentProfile = studentProfileRepository.findById(accountId).orElse(null);
        }

        TeacherProfile teacherProfile = null;
        if (request.getRole() == RoleType.TEACHER) {
            teacherProfile = teacherProfileRepository.findById(accountId).orElseGet(() ->
                    TeacherProfile.builder()
                            .accountId(accountId)
                            .account(targetAccount)
                            .teacherCode(request.getTeacherCode() != null && !request.getTeacherCode().isBlank()
                                    ? request.getTeacherCode().trim()
                                    : "GV" + String.format("%04d", accountId))
                            .build()
            );
            if (request.getTeacherCode() != null && !request.getTeacherCode().isBlank()) {
                teacherProfile.setTeacherCode(request.getTeacherCode().trim());
            }
            teacherProfile.setSpecialization(request.getSpecialization());
            teacherProfile.setToeicScore(request.getToeicScore());
            teacherProfile.setExperienceYears(request.getExperienceYears());
            teacherProfile.setCertificateDetails(request.getCertificateDetails());
            teacherProfile.setUpdatedAt(LocalDateTime.now());
            teacherProfileRepository.save(teacherProfile);
        } else {
            teacherProfile = teacherProfileRepository.findById(accountId).orElse(null);
        }

        // 8. Ghi nhật ký kiểm toán (AccountAuditLog)
        String description = String.format("Admin id=%d chỉnh sửa thông tin tài khoản id=%d (Email: %s, Role: %s, Status: %s)",
                adminId, accountId, targetAccount.getEmail(), targetAccount.getRole().getRoleCode(), targetAccount.getStatusAccount());
        auditLogService.log(targetAccount, AuditActionType.UPDATE_PROFILE, description, clientIp, userAgent, AuditStatus.SUCCESS);
        auditLogService.log(adminAccount, AuditActionType.UPDATE_PROFILE, description, clientIp, userAgent, AuditStatus.SUCCESS);

        log.info("Admin id={} successfully updated accountId={}", adminId, accountId);
        return accountMapper.toAccountProfileResponse(targetAccount, profile, studentProfile, teacherProfile);
    }

    @Override
    @Transactional
    public String uploadAccountAvatar(Long accountId, MultipartFile file, Long adminId, String clientIp, String userAgent) {
        Account targetAccount = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Account adminAccount = accountRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        UserProfile profile = userProfileRepository.findById(accountId).orElseGet(() ->
                UserProfile.builder()
                        .accountId(accountId)
                        .account(targetAccount)
                        .build()
        );

        String oldAvatarUrl = profile.getAvatarUrl();
        String newAvatarUrl = fileStorageService.uploadFile("avatars", file);
        profile.setAvatarUrl(newAvatarUrl);
        profile.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(profile);

        if (oldAvatarUrl != null && !oldAvatarUrl.isBlank()) {
            try {
                fileStorageService.deleteFile(oldAvatarUrl);
            } catch (Exception e) {
                log.warn("Failed to delete old avatar: {}", oldAvatarUrl, e);
            }
        }

        String description = String.format("Admin id=%d tải lên ảnh đại diện mới cho tài khoản id=%d", adminId, accountId);
        auditLogService.log(targetAccount, AuditActionType.UPDATE_AVATAR, description, clientIp, userAgent, AuditStatus.SUCCESS);
        auditLogService.log(adminAccount, AuditActionType.UPDATE_AVATAR, description, clientIp, userAgent, AuditStatus.SUCCESS);

        log.info("Admin id={} updated avatar for accountId={}", adminId, accountId);
        return newAvatarUrl;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AccountAuditLogResponse> getAllAuditLogs(AuditActionType actionType, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Specification<AccountAuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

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
}

