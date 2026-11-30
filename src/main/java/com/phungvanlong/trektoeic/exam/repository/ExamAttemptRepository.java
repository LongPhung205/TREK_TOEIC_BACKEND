package com.phungvanlong.trektoeic.exam.repository;

import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Collection;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    Optional<ExamAttempt> findByIdAndAccountId(Long id, Long accountId);

    Optional<ExamAttempt> findFirstByAccountIdAndTestIdAndStatusAndMode(
            Long accountId, Long testId, AttemptStatus status, AttemptMode mode);

    List<ExamAttempt> findByAccountIdAndStatus(Long accountId, AttemptStatus status);

    List<ExamAttempt> findByAccountIdAndTestIdInOrderByStartedAtDesc(Long accountId, Collection<Long> testIds);

    Page<ExamAttempt> findByAccountIdAndStatusOrderBySubmittedAtDesc(Long accountId, AttemptStatus status, Pageable pageable);

    Page<ExamAttempt> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    @Query("SELECT COUNT(a) FROM ExamAttempt a WHERE a.test.id = :testId AND a.status = 'COMPLETED' AND a.mode = 'FULL_TEST'")
    long countCompletedAttemptsByTestId(@Param("testId") Long testId);

    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END FROM ExamAttempt a WHERE a.account.id = :accountId AND a.test.id = :testId AND a.status = 'COMPLETED' AND a.mode = 'FULL_TEST'")
    boolean hasCompletedAttempt(@Param("accountId") Long accountId, @Param("testId") Long testId);

    @Query("SELECT a.test.id, COUNT(a.id) FROM ExamAttempt a WHERE a.test.id IN :testIds AND a.status = 'COMPLETED' AND a.mode = 'FULL_TEST' GROUP BY a.test.id")
    List<Object[]> countCompletedAttemptsByTestIdsIn(@Param("testIds") List<Long> testIds);

    @Query("SELECT DISTINCT a.test.id FROM ExamAttempt a WHERE a.account.id = :accountId AND a.test.id IN :testIds AND a.status = 'COMPLETED' AND a.mode = 'FULL_TEST'")
    Set<Long> findCompletedTestIdsByAccountIdAndTestIdsIn(@Param("accountId") Long accountId, @Param("testIds") List<Long> testIds);

    @Query("SELECT a FROM ExamAttempt a WHERE a.account.id = :accountId AND a.test.id IN :testIds AND a.status = 'IN_PROGRESS' AND a.mode = 'FULL_TEST'")
    List<ExamAttempt> findInProgressAttemptsByAccountIdAndTestIdsIn(@Param("accountId") Long accountId, @Param("testIds") List<Long> testIds);
}
