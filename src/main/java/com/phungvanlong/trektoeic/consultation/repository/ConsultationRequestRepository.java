package com.phungvanlong.trektoeic.consultation.repository;

import com.phungvanlong.trektoeic.consultation.entity.ConsultationRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsultationRequestRepository extends JpaRepository<ConsultationRequest, Long> {
    List<ConsultationRequest> findAllByIsDeletedFalseOrderByCreatedAtDesc();
}
