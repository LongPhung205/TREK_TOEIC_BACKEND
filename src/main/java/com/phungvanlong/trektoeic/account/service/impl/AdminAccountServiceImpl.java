package com.phungvanlong.trektoeic.account.service.impl;

import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateRoleRequest;
import com.phungvanlong.trektoeic.account.dto.request.AdminUpdateStatusRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountItemResponse;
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
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminAccountItemResponse> getAccounts(String keyword, RoleType role, AccountStatus status, Pageable pageable) {
        Specification<Account> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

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

