package com.phungvanlong.trektoeic.learning.repository;

import com.phungvanlong.trektoeic.learning.entity.RemediationPlanAvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RemediationPlanAvailabilitySlotRepository extends JpaRepository<RemediationPlanAvailabilitySlot, Long> {
    List<RemediationPlanAvailabilitySlot> findByPlan_IdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(Long planId);
    void deleteByPlan_Id(Long planId);
}
