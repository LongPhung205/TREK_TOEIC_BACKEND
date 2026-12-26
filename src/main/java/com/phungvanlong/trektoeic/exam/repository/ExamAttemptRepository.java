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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    Optional<ExamAttempt> findByIdAndAccountId(Long id, Long accountId);

    Optional<ExamAttempt> findByLiveExamSessionIdAndAccountId(Long liveExamSessionId, Long accountId);

    List<ExamAttempt> findByLiveExamSessionIdAndStatusOrderBySubmittedAtAsc(Long liveExamSessionId, AttemptStatus status);

    Optional<ExamAttempt> findFirstByAccountIdAndTestIdAndStatusAndMode(
            Long accountId, Long testId, AttemptStatus status, AttemptMode mode);

    List<ExamAttempt> findByAccountIdAndStatus(Long accountId, AttemptStatus status);

    List<ExamAttempt> findByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtAsc(
            Long accountId, AttemptStatus status, AttemptMode mode);

    Optional<ExamAttempt> findFirstByAccount_IdAndModeAndStatusAndSubmittedAtIsNotNullOrderBySubmittedAtDesc(
            Long accountId, AttemptMode mode, AttemptStatus status);

    Optional<ExamAttempt> findFirstByAccount_IdAndStatusAndModeAndTest_TestTypeOrderBySubmittedAtDesc(
            Long accountId, AttemptStatus status, AttemptMode mode, com.phungvanlong.trektoeic.question.enums.TestType testType);

    Optional<ExamAttempt> findFirstByAccount_IdAndStatusOrderByStartedAtDesc(Long accountId, AttemptStatus status);

    long countByAccount_IdAndStatusAndModeIn(Long accountId, AttemptStatus status, Collection<AttemptMode> modes);

    @Query("SELECT COALESCE(SUM(a.timeSpentSeconds), 0) FROM ExamAttempt a WHERE a.account.id = :accountId AND a.status = :status")
    Long sumCompletedTimeByAccountId(@Param("accountId") Long accountId, @Param("status") AttemptStatus status);

    @Query(value = "SELECT DISTINCT CAST(submitted_at AS DATE) FROM test_attempts WHERE account_id = :accountId AND status = 'COMPLETED' AND submitted_at >= :fromDate ORDER BY CAST(submitted_at AS DATE) DESC", nativeQuery = true)
    List<LocalDate> findCompletedAttemptDatesSince(@Param("accountId") Long accountId, @Param("fromDate") LocalDateTime fromDate);

    List<ExamAttempt> findByAccountIdAndTestIdInOrderByStartedAtDesc(Long accountId, Collection<Long> testIds);

    Page<ExamAttempt> findByAccountIdAndStatusOrderBySubmittedAtDesc(Long accountId, AttemptStatus status, Pageable pageable);

    @Query(value = "SELECT a FROM ExamAttempt a JOIN FETCH a.test t WHERE a.account.id = :accountId AND a.status = :status AND (:category = 'ALL' OR (:category = 'PRACTICE' AND (a.mode <> com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST OR t.testType = com.phungvanlong.trektoeic.question.enums.TestType.SKILL_PRACTICE)) OR (:category = 'MOCK' AND a.mode = com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST AND t.testType = com.phungvanlong.trektoeic.question.enums.TestType.FULL_TEST) OR (:category = 'TEST' AND a.mode = com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST AND t.testType <> com.phungvanlong.trektoeic.question.enums.TestType.FULL_TEST AND t.testType <> com.phungvanlong.trektoeic.question.enums.TestType.SKILL_PRACTICE)) AND a.submittedAt >= :fromDate AND a.submittedAt < :toDateExclusive AND (:keyword = '' OR LOWER(t.testCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(t.series) LIKE LOWER(CONCAT('%', :keyword, '%'))) ",
            countQuery = "SELECT COUNT(a) FROM ExamAttempt a JOIN a.test t WHERE a.account.id = :accountId AND a.status = :status AND (:category = 'ALL' OR (:category = 'PRACTICE' AND (a.mode <> com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST OR t.testType = com.phungvanlong.trektoeic.question.enums.TestType.SKILL_PRACTICE)) OR (:category = 'MOCK' AND a.mode = com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST AND t.testType = com.phungvanlong.trektoeic.question.enums.TestType.FULL_TEST) OR (:category = 'TEST' AND a.mode = com.phungvanlong.trektoeic.exam.enums.AttemptMode.FULL_TEST AND t.testType <> com.phungvanlong.trektoeic.question.enums.TestType.FULL_TEST AND t.testType <> com.phungvanlong.trektoeic.question.enums.TestType.SKILL_PRACTICE)) AND a.submittedAt >= :fromDate AND a.submittedAt < :toDateExclusive AND (:keyword = '' OR LOWER(t.testCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(t.series) LIKE LOWER(CONCAT('%', :keyword, '%'))) ")
    Page<ExamAttempt> findHistoryByAccountId(
            @Param("accountId") Long accountId,
            @Param("status") AttemptStatus status,
            @Param("category") String category,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            @Param("keyword") String keyword,
            Pageable pageable);

    long countByAccount_IdAndStatus(Long accountId, AttemptStatus status);

    Optional<ExamAttempt> findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtDesc(
            Long accountId, AttemptStatus status, AttemptMode mode);

    Optional<ExamAttempt> findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtAsc(
            Long accountId, AttemptStatus status, AttemptMode mode);

    Optional<ExamAttempt> findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderByTotalScoreDesc(
            Long accountId, AttemptStatus status, AttemptMode mode);

    List<ExamAttempt> findTop10ByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtDesc(
            Long accountId, AttemptStatus status, AttemptMode mode);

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
