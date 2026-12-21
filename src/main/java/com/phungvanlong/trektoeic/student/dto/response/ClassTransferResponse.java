package com.phungvanlong.trektoeic.student.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassTransferResponse {
    private Long id;
    private Long studentAccountId;
    private String studentName;
    private String studentEmail;
    private Long fromClassId;
    private String fromClassCode;
    private String fromClassName;
    private Long toClassId;
    private String toClassCode;
    private String toClassName;
    private String requestReason;
    private TransferStatus status;
    private Long approvedById;
    private String approvedByName;
    private String approvalNote;
    private LocalDateTime createdAt;
}
