package com.phungvanlong.trektoeic.learning.repository;

import java.util.List;
import java.util.Optional;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RemediationPlanDayRepository extends JpaRepository<RemediationPlanDay, Long> {

    List<RemediationPlanDay> findByPlan_IdAndIsDeletedFalseOrderByDayNumberAsc(Long planId);

    Optional<RemediationPlanDay> findByIdAndPlan_IdAndPlan_Account_IdAndIsDeletedFalse(
            Long id, Long planId, Long accountId);

    Optional<RemediationPlanDay> findByAttempt_IdAndIsDeletedFalse(Long attemptId);
}
