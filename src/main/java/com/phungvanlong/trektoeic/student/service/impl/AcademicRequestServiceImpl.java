package com.phungvanlong.trektoeic.student.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.student.dto.request.ApproveTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateClassTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateSuspensionRequest;
import com.phungvanlong.trektoeic.student.dto.request.ResumeStudyRequest;
import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.student.entity.StudentClassTransfer;
import com.phungvanlong.trektoeic.student.entity.StudentSuspension;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;
import com.phungvanlong.trektoeic.student.mapper.StudentMapper;
import com.phungvanlong.trektoeic.student.repository.StudentClassTransferRepository;
import com.phungvanlong.trektoeic.student.repository.StudentSuspensionRepository;
import com.phungvanlong.trektoeic.student.service.AcademicRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AcademicRequestServiceImpl implements AcademicRequestService {

    private final StudentClassTransferRepository transferRepository;
    private final StudentSuspensionRepository suspensionRepository;
    private final CourseClassRepository classRepository;
    private final ClassRegistrationWindow registrationWindow;
    private final AccountRepository accountRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final StudentMapper studentMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ClassTransferResponse> getAllTransfers(TransferStatus status) {
        List<StudentClassTransfer> list = (status != null)
                ? transferRepository.findByStatusAndIsDeletedFalse(status)
                : transferRepository.findAllByIsDeletedFalseOrderByCreatedAtDesc();

        return list.stream().map(this::mapTransferToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ClassTransferResponse createTransfer(CreateClassTransferRequest request) {
        Account student = accountRepository.findById(request.getStudentAccountId())
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        CourseClass fromClass = classRepository.findById(request.getFromClassId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        CourseClass toClass = classRepository.findById(request.getToClassId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (fromClass.getId().equals(toClass.getId())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Lớp chuyển đến không được trùng với lớp hiện tại");
        }

        StudentClassTransfer transfer = StudentClassTransfer.builder()
                .student(student)
                .fromClass(fromClass)
                .toClass(toClass)
                .requestReason(request.getRequestReason())
                .status(TransferStatus.PENDING)
                .build();

        StudentClassTransfer saved = transferRepository.save(transfer);
        log.info("Created class transfer request id {} for student {}", saved.getId(), student.getId());
        return mapTransferToResponse(saved);
    }

    @Override
    @Transactional
    public ClassTransferResponse approveTransfer(Long transferId, ApproveTransferRequest request, Long adminAccountId) {
        StudentClassTransfer transfer = transferRepository.findById(transferId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TRANSFER_REQUEST_NOT_FOUND));

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Yêu cầu chuyển lớp không ở trạng thái chờ duyệt");
        }

        CourseClass toClass = transfer.getToClass();
        if (toClass.getCurrentStudents() >= toClass.getMaxStudents()) {
            throw new AppException(ErrorCode.CLASS_FULL,
                    "Lớp muốn chuyển đến đã đủ sĩ số tối đa (" + toClass.getMaxStudents() + " học viên)");
        }

        CourseClass fromClass = transfer.getFromClass();

        // Transactional balancing: decrement fromClass, increment toClass
        fromClass.setCurrentStudents(Math.max(0, fromClass.getCurrentStudents() - 1));
        fromClass.setStatus(registrationWindow.statusAfterSeatRelease(
                fromClass.getStatus(), fromClass.getStartDate()));
        classRepository.save(fromClass);

        toClass.setCurrentStudents(toClass.getCurrentStudents() + 1);
        if (toClass.getCurrentStudents() >= toClass.getMaxStudents()) {
            toClass.setStatus(ClassStatus.FULL);
        }
        classRepository.save(toClass);

        // Update student enrollment to toClass
        List<CourseEnrollment> enrollments = enrollmentRepository
                .findByCourseClassIdAndStatusAndIsDeletedFalse(fromClass.getId(), EnrollmentStatus.PAID);

        enrollments.stream()
                .filter(e -> Objects.equals(e.getAccountId(), transfer.getStudent().getId()))
                .findFirst()
                .ifPresent(e -> {
                    e.setCourseClass(toClass);
                    enrollmentRepository.save(e);
                    log.info("Transferred course enrollment id {} to class {}", e.getId(), toClass.getId());
                });

        // Update transfer status
        Account admin = adminAccountId != null ? accountRepository.findById(adminAccountId).orElse(null) : null;
        transfer.setStatus(TransferStatus.APPROVED);
        transfer.setApprovedBy(admin);
        transfer.setApprovalNote(request != null ? request.getApprovalNote() : "Phê duyệt chuyển lớp");

        StudentClassTransfer saved = transferRepository.save(transfer);
        log.info("Approved class transfer id {}", saved.getId());
        return mapTransferToResponse(saved);
    }

    @Override
    @Transactional
    public ClassTransferResponse rejectTransfer(Long transferId, String rejectionNote, Long adminAccountId) {
        StudentClassTransfer transfer = transferRepository.findById(transferId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TRANSFER_REQUEST_NOT_FOUND));

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Yêu cầu chuyển lớp không ở trạng thái chờ duyệt");
        }

        Account admin = adminAccountId != null ? accountRepository.findById(adminAccountId).orElse(null) : null;
        transfer.setStatus(TransferStatus.REJECTED);
        transfer.setApprovedBy(admin);
        transfer.setApprovalNote(rejectionNote);

        StudentClassTransfer saved = transferRepository.save(transfer);
        log.info("Rejected class transfer id {}", saved.getId());
        return mapTransferToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentSuspensionResponse> getAllSuspensions(SuspensionStatus status) {
        List<StudentSuspension> list = (status != null)
                ? suspensionRepository.findByStatusAndIsDeletedFalse(status)
                : suspensionRepository.findAllByIsDeletedFalseOrderByCreatedAtDesc();

        return list.stream().map(this::mapSuspensionToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StudentSuspensionResponse createSuspension(CreateSuspensionRequest request) {
        Account student = accountRepository.findById(request.getStudentAccountId())
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        CourseClass cls = classRepository.findById(request.getClassId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        // Count completed sessions before suspension
        int completedSessions = (int) scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(
                cls.getId(), SessionStatus.COMPLETED);

        // Free up 1 seat in current class
        cls.setCurrentStudents(Math.max(0, cls.getCurrentStudents() - 1));
        cls.setStatus(registrationWindow.statusAfterSeatRelease(cls.getStatus(), cls.getStartDate()));
        classRepository.save(cls);

        int months = (request.getMonths() != null && request.getMonths() >= 1 && request.getMonths() <= 6)
                ? request.getMonths()
                : 6;

        LocalDate now = LocalDate.now();
        LocalDate expired = now.plusMonths(months);

        StudentSuspension suspension = StudentSuspension.builder()
                .student(student)
                .courseClass(cls)
                .completedSessionsCount(completedSessions)
                .reason(request.getReason())
                .suspendedAt(now)
                .expiredDate(expired)
                .status(SuspensionStatus.SUSPENDED)
                .build();

        StudentSuspension saved = suspensionRepository.save(suspension);
        log.info("Created suspension record id {} for student {} with completed {} sessions",
                saved.getId(), student.getId(), completedSessions);

        return mapSuspensionToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuggestedClassForResumeDto> getSuggestedClassesForResume(Long suspensionId) {
        StudentSuspension suspension = suspensionRepository.findById(suspensionId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.SUSPENSION_REQUEST_NOT_FOUND));

        Course course = suspension.getCourseClass().getCourse();
        int studentProgress = suspension.getCompletedSessionsCount() != null ? suspension.getCompletedSessionsCount()
                : 0;

        // Query active candidate classes of the same course
        List<CourseClass> candidateClasses = classRepository
                .findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(course.getId()).stream()
                .filter(c -> c.getStatus() == ClassStatus.OPEN || c.getStatus() == ClassStatus.IN_PROGRESS)
                .filter(c -> c.getCurrentStudents() < c.getMaxStudents())
                .collect(Collectors.toList());

        List<SuggestedClassForResumeDto> suggestions = new ArrayList<>();

        for (CourseClass c : candidateClasses) {
            int classCompleted = (int) scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(
                    c.getId(), SessionStatus.COMPLETED);
            int delta = Math.abs(classCompleted - studentProgress);

            suggestions.add(SuggestedClassForResumeDto.builder()
                    .classId(c.getId())
                    .classCode(c.getClassCode())
                    .className(c.getClassName())
                    .currentStudents(c.getCurrentStudents())
                    .maxStudents(c.getMaxStudents())
                    .completedSessions(classCompleted)
                    .totalSessions(c.getCourse() != null && c.getCourse().getTotalSessions() != null
                            ? c.getCourse().getTotalSessions()
                            : 24)
                    .startDate(c.getStartDate())
                    .endDate(c.getEndDate())
                    .scheduleText(c.getScheduleText())
                    .matchDelta(delta)
                    .build());
        }

        // Sort by closest progress match
        suggestions.sort(Comparator.comparingInt(SuggestedClassForResumeDto::getMatchDelta));
        return suggestions;
    }

    @Override
    @Transactional
    public StudentSuspensionResponse resumeStudy(Long suspensionId, ResumeStudyRequest request) {
        StudentSuspension suspension = suspensionRepository.findById(suspensionId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.SUSPENSION_REQUEST_NOT_FOUND));

        if (suspension.getStatus() != SuspensionStatus.SUSPENDED) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Hồ sơ bảo lưu này không ở trạng thái SUSPENDED");
        }

        if (LocalDate.now().isAfter(suspension.getExpiredDate())) {
            suspension.setStatus(SuspensionStatus.EXPIRED);
            suspensionRepository.save(suspension);
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Hồ sơ bảo lưu đã hết hạn 6 tháng, không thể kích hoạt học lại");
        }

        CourseClass targetClass = classRepository.findById(request.getResumedClassId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (targetClass.getCurrentStudents() >= targetClass.getMaxStudents()) {
            throw new AppException(ErrorCode.CLASS_FULL,
                    "Lớp tiếp nhận đã đủ sĩ số tối đa (" + targetClass.getMaxStudents() + " học viên)");
        }

        // Increment targetClass students
        targetClass.setCurrentStudents(targetClass.getCurrentStudents() + 1);
        if (targetClass.getCurrentStudents() >= targetClass.getMaxStudents()) {
            targetClass.setStatus(ClassStatus.FULL);
        }
        classRepository.save(targetClass);

        suspension.setStatus(SuspensionStatus.RESUMED);
        suspension.setResumedClass(targetClass);

        StudentSuspension saved = suspensionRepository.save(suspension);
        log.info("Student {} resumed study into class {}", suspension.getStudent().getId(), targetClass.getId());

        return mapSuspensionToResponse(saved);
    }

    private ClassTransferResponse mapTransferToResponse(StudentClassTransfer transfer) {
        return studentMapper.toTransferResponse(transfer);
    }

    private StudentSuspensionResponse mapSuspensionToResponse(StudentSuspension suspension) {
        return studentMapper.toSuspensionResponse(suspension);
    }
}
