package com.phungvanlong.trektoeic.account.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.account.dto.request.ChangePasswordRequest;
import com.phungvanlong.trektoeic.account.dto.request.UpdateProfileRequest;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.mapper.AccountMapper;
import com.phungvanlong.trektoeic.account.repository.AccountAuditLogRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserNotificationSettingRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.account.service.impl.AccountServiceImpl;
import com.phungvanlong.trektoeic.auth.repository.AccountSessionRepository;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private UserProfileRepository userProfileRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private TeacherProfileRepository teacherProfileRepository;
    @Mock
    private UserNotificationSettingRepository notificationSettingRepository;
    @Mock
    private AccountSessionRepository accountSessionRepository;
    @Mock
    private AccountAuditLogRepository auditLogRepository;
    @Mock
    private AccountAuditLogService auditLogService;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailService emailService;
    @Mock
    private TokenBlacklistService tokenBlacklistService;
    @Mock
    private AccountMapper accountMapper;

    @InjectMocks
    private AccountServiceImpl accountService;

    private Role studentRole;
    private Role teacherRole;
    private Account studentAccount;
    private UserProfile userProfile;

    @BeforeEach
    void setUp() {
        studentRole = Role.builder().id(1).roleCode(RoleType.STUDENT).roleName("Học viên").build();
        teacherRole = Role.builder().id(2).roleCode(RoleType.TEACHER).roleName("Giảng viên").build();

        studentAccount = Account.builder()
                .id(1L)
                .email("student@test.com")
                .phoneNumber("0912345678")
                .passwordHash("hashedOldPassword")
                .role(studentRole)
                .statusAccount(AccountStatus.ACTIVE)
                .build();

        userProfile = UserProfile.builder()
                .accountId(1L)
                .account(studentAccount)
                .fullName("Nguyen Van A")
                .gender(Gender.MALE)
                .dateOfBirth(LocalDate.of(2000, 1, 1))
                .build();
    }

    @Test
    void getProfile_ShouldReturnProfile() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(userProfile));
        when(studentProfileRepository.findById(1L)).thenReturn(Optional.empty());
        when(teacherProfileRepository.findById(1L)).thenReturn(Optional.empty());

        AccountProfileResponse mappedResponse = AccountProfileResponse.builder()
                .id(1L)
                .email("student@test.com")
                .fullName("Nguyen Van A")
                .build();
        when(accountMapper.toAccountProfileResponse(any(), any(), any(), any())).thenReturn(mappedResponse);

        AccountProfileResponse result = accountService.getProfile(1L);

        assertNotNull(result);
        assertEquals("Nguyen Van A", result.getFullName());
    }

    @Test
    void updateProfile_WhenRoleIsStudent_ShouldUpdateTargetScore() {
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .fullName("Nguyen Van B")
                .phoneNumber("0912345678")
                .targetScore(850)
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(userProfile));
        when(studentProfileRepository.findById(1L)).thenReturn(Optional.empty());

        when(accountMapper.toAccountProfileResponse(any(), any(), any(), any()))
                .thenReturn(AccountProfileResponse.builder().fullName("Nguyen Van B").build());

        AccountProfileResponse result = accountService.updateProfile(1L, request, "127.0.0.1", "Chrome");

        assertNotNull(result);
        assertEquals("Nguyen Van B", userProfile.getFullName());
        verify(studentProfileRepository).save(any(StudentProfile.class));
        verify(userProfileRepository).save(userProfile);
        verify(accountRepository).save(studentAccount);
    }

    @Test
    void googleAccountCanSetProfilePhone() {
        studentAccount.setPhoneNumber(null);
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .fullName("Nguyen Van A")
                .phoneNumber("0912345678")
                .build();
        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(userProfile));
        when(accountMapper.toAccountProfileResponse(any(), any(), any(), any()))
                .thenReturn(AccountProfileResponse.builder().fullName("Nguyen Van A").build());

        accountService.updateProfile(1L, request, "127.0.0.1", "Chrome");

        assertEquals("0912345678", studentAccount.getPhoneNumber());
        verify(accountRepository).existsByPhoneNumber("0912345678");
        verify(accountRepository).save(studentAccount);
    }

    @Test
    void changePassword_WhenCorrectOldPassword_ShouldEncodeAndSendEmail() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPassword123@")
                .newPassword("NewPassword123@")
                .confirmPassword("NewPassword123@")
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(userProfile));
        when(passwordEncoder.matches("OldPassword123@", "hashedOldPassword")).thenReturn(true);
        when(passwordEncoder.matches("NewPassword123@", "hashedOldPassword")).thenReturn(false);
        when(passwordEncoder.encode("NewPassword123@")).thenReturn("hashedNewPassword");

        accountService.changePassword(1L, request, "127.0.0.1", "Chrome");

        assertEquals("hashedNewPassword", studentAccount.getPasswordHash());
        verify(accountRepository).save(studentAccount);
        verify(emailService).sendPasswordChangedAlertEmail(eq("student@test.com"), eq("Nguyen Van A"), anyString(), eq("127.0.0.1"), eq("Chrome"), any(Locale.class));
    }

    @Test
    void changePassword_WhenIncorrectOldPassword_ShouldThrowException() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("WrongPassword123@")
                .newPassword("NewPassword123@")
                .confirmPassword("NewPassword123@")
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(passwordEncoder.matches("WrongPassword123@", "hashedOldPassword")).thenReturn(false);

        AppException ex = assertThrows(AppException.class, () -> accountService.changePassword(1L, request, "127.0.0.1", "Chrome"));
        assertEquals(ErrorCode.CURRENT_PASSWORD_INCORRECT, ex.getErrorCode());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void changePassword_WhenNewSameAsOld_ShouldThrowException() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPassword123@")
                .newPassword("OldPassword123@")
                .confirmPassword("OldPassword123@")
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(passwordEncoder.matches("OldPassword123@", "hashedOldPassword")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> accountService.changePassword(1L, request, "127.0.0.1", "Chrome"));
        assertEquals(ErrorCode.NEW_PASSWORD_SAME_AS_OLD, ex.getErrorCode());
    }

    @Test
    void uploadAvatar_WhenValidFile_ShouldUploadToMinioAndUpdateProfile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", new byte[]{1, 2, 3, 4}
        );

        when(accountRepository.findById(1L)).thenReturn(Optional.of(studentAccount));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.of(userProfile));
        when(fileStorageService.uploadFile("avatars", file)).thenReturn("http://localhost:9000/trek-toeic/avatars/new.png");

        String resultUrl = accountService.uploadAvatar(1L, file, "127.0.0.1", "Chrome");

        assertEquals("http://localhost:9000/trek-toeic/avatars/new.png", resultUrl);
        assertEquals("http://localhost:9000/trek-toeic/avatars/new.png", userProfile.getAvatarUrl());
        verify(userProfileRepository).save(userProfile);
    }
}
