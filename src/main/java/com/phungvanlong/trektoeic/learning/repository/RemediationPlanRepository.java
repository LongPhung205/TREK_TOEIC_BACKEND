package com.phungvanlong.trektoeic.learning.repository;

import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RemediationPlanRepository extends JpaRepository<RemediationPlan, Long> {

    Optional<RemediationPlan> findByIdAndAccount_IdAndIsDeletedFalse(Long id, Long accountId);
}
