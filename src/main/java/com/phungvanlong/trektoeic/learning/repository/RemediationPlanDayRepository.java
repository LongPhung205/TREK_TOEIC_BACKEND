package com.phungvanlong.trektoeic.learning.repository;

import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RemediationPlanDayRepository extends JpaRepository<RemediationPlanDay, Long> {

    List<RemediationPlanDay> findByPlan_IdAndIsDeletedFalseOrderByDayNumberAsc(Long planId);

    Optional<RemediationPlanDay> findByIdAndPlan_IdAndPlan_Account_IdAndIsDeletedFalse(
            Long id, Long planId, Long accountId);
}
