package com.phungvanlong.trektoeic.consultation.dto;

import lombok.*;
import lombok.Data;
import com.phungvanlong.trektoeic.consultation.entity.ConsultationStatus;
import jakarta.validation.constraints.Size;

@Data
public class UpdateConsultationRequest {
    private ConsultationStatus status;
    @Size(max = 4000)
    private String adminNote;
}
