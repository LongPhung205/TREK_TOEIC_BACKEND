package com.phungvanlong.trektoeic.student.service;

import com.phungvanlong.trektoeic.student.dto.request.ApproveTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateClassTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateSuspensionRequest;
import com.phungvanlong.trektoeic.student.dto.request.ResumeStudyRequest;
import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;

import java.util.List;

public interface AcademicRequestService {

    List<ClassTransferResponse> getAllTransfers(TransferStatus status);

    ClassTransferResponse createTransfer(CreateClassTransferRequest request);

    ClassTransferResponse approveTransfer(Long transferId, ApproveTransferRequest request, Long adminAccountId);

    ClassTransferResponse rejectTransfer(Long transferId, String rejectionNote, Long adminAccountId);

    List<StudentSuspensionResponse> getAllSuspensions(SuspensionStatus status);

    StudentSuspensionResponse createSuspension(CreateSuspensionRequest request);

    List<SuggestedClassForResumeDto> getSuggestedClassesForResume(Long suspensionId);

    StudentSuspensionResponse resumeStudy(Long suspensionId, ResumeStudyRequest request);
}
