package com.phungvanlong.trektoeic.account.repository;

import static org.junit.jupiter.api.Assertions.*;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Test
    @DisplayName("Lưu và tìm kiếm Account thành công cùng quan hệ Role & UserProfile")
    void testSaveAndFindAccount() {
        Role studentRole = roleRepository.findByRoleCode(RoleType.STUDENT)
                .orElseThrow(() -> new IllegalStateException("STUDENT role not found from Flyway seed"));

        Account account = Account.builder()
                .email("test.student@example.com")
                .phoneNumber("0987654321")
                .passwordHash("$2a$10$hashedpasswordforexample")
                .role(studentRole)
                .statusAccount(AccountStatus.ACTIVE)
                .failedAttempts(0)
                .build();

        Account savedAccount = accountRepository.save(account);
        assertNotNull(savedAccount.getId());

        UserProfile profile = UserProfile.builder()
                .account(savedAccount)
                .fullName("Nguyen Van A")
                .build();
        userProfileRepository.save(profile);

        Optional<Account> found = accountRepository.findByIdentifier("test.student@example.com");
        assertTrue(found.isPresent());
        assertEquals("0987654321", found.get().getPhoneNumber());
        assertEquals(RoleType.STUDENT, found.get().getRole().getRoleCode());

        Optional<Account> foundByPhone = accountRepository.findByIdentifier("0987654321");
        assertTrue(foundByPhone.isPresent());
        assertEquals("test.student@example.com", foundByPhone.get().getEmail());
    }
}

