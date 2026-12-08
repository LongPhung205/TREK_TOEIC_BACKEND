package com.phungvanlong.trektoeic.learning.repository;

import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanStatus;

@Repository
public interface RemediationPlanRepository extends JpaRepository<RemediationPlan, Long> {

    Optional<RemediationPlan> findByIdAndAccount_IdAndIsDeletedFalse(Long id, Long accountId);

    @EntityGraph(attributePaths = {"days", "baselineAttempt", "baselineAttempt.test"})
    List<RemediationPlan> findByAccount_IdAndIsDeletedFalseOrderByCreatedAtDesc(Long accountId);

    @EntityGraph(attributePaths = {"days", "baselineAttempt", "baselineAttempt.test"})
    Optional<RemediationPlan> findFirstByAccount_IdAndStatusAndIsDeletedFalseOrderByCreatedAtDesc(
            Long accountId, RemediationPlanStatus status);
}
