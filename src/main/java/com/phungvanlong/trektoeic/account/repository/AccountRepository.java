package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {

    Optional<Account> findByEmail(String email);

    List<Account> findAllByEmailIgnoreCase(String email);

    Optional<Account> findByPhoneNumber(String phoneNumber);

    @Query("SELECT a FROM Account a LEFT JOIN FETCH a.userProfile LEFT JOIN FETCH a.studentProfile WHERE a.id = :accountId AND a.isDeleted = false")
    Optional<Account> findStudentDashboardAccount(@Param("accountId") Long accountId);

    @Query("SELECT a FROM Account a JOIN FETCH a.role WHERE (a.email = :identifier OR a.phoneNumber = :identifier) AND a.isDeleted = false")
    Optional<Account> findByIdentifier(@Param("identifier") String identifier);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    long countByIsDeletedFalse();

    long countByRoleRoleCodeAndIsDeletedFalse(RoleType roleCode);

    long countByStatusAccountAndIsDeletedFalse(AccountStatus statusAccount);

    @Query("SELECT a FROM Account a JOIN FETCH a.role r LEFT JOIN FETCH a.userProfile p WHERE r.roleCode = com.phungvanlong.trektoeic.account.enums.RoleType.TEACHER AND a.isDeleted = false AND a.statusAccount = com.phungvanlong.trektoeic.account.enums.AccountStatus.ACTIVE ORDER BY p.fullName ASC")
    List<Account> findActiveTeachers();

    @Query("SELECT a FROM Account a JOIN FETCH a.role r LEFT JOIN FETCH a.userProfile p WHERE r.roleCode = com.phungvanlong.trektoeic.account.enums.RoleType.TEACHER AND a.isDeleted = false ORDER BY p.fullName ASC")
    List<Account> findAllTeachersForAttendance();
}
