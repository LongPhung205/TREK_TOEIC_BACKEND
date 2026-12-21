package com.phungvanlong.trektoeic.consultation.service;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.consultation.dto.CreateConsultationRequest;
import com.phungvanlong.trektoeic.consultation.dto.UpdateConsultationRequest;
import com.phungvanlong.trektoeic.consultation.entity.ConsultationRequest;
import com.phungvanlong.trektoeic.consultation.entity.ConsultationStatus;
import com.phungvanlong.trektoeic.consultation.repository.ConsultationRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ConsultationRequestService {
    private final ConsultationRequestRepository repository;

    @Transactional
    public ConsultationRequest create(CreateConsultationRequest request) {
        return repository.save(ConsultationRequest.builder()
            .fullName(request.getFullName().trim())
            .phone(request.getPhone().trim())
            .socialLink(trimToNull(request.getSocialLink()))
            .school(trimToNull(request.getSchool()))
            .purpose(request.getPurpose())
            .currentLevel(request.getCurrentLevel())
            .targetScore(request.getTargetScore())
            .trackType(request.getTrackType())
            .contactTime(request.getContactTime())
            .status(ConsultationStatus.PENDING)
            .build());
    }

    @Transactional(readOnly = true)
    public List<ConsultationRequest> findAll() {
        return repository.findAllByIsDeletedFalseOrderByCreatedAtDesc();
    }

    @Transactional
    public ConsultationRequest update(Long id, UpdateConsultationRequest request) {
        ConsultationRequest item = repository.findById(id)
            .filter(value -> !value.isDeleted())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (request.getStatus() != null) item.setStatus(request.getStatus());
        if (request.getAdminNote() != null) item.setAdminNote(request.getAdminNote().trim());
        return item;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
