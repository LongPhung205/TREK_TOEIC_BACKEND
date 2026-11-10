package com.phungvanlong.trektoeic.attendance.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.StudentAttendanceItemRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.StudentRosterItemResponse;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.attendance.service.AttendanceService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AttendanceServiceImpl implements AttendanceService {

    private final ClassAttendanceRepository classAttendanceRepository;
    private final CourseClassRepository courseClassRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AccountRepository accountRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getSessionAttendance(Long classId, Integer sessionOrder) {
        if (!courseClassRepository.existsById(classId)) {
            throw new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + classId);
        }

        return classAttendanceRepository.findByCourseClassIdAndSessionOrderAndIsDeletedFalse(classId, sessionOrder)
                .stream()
                .map(this::mapToAttendanceResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<AttendanceRecordResponse> recordAttendance(Long classId, Long teacherAccountId, RecordAttendanceRequest request) {
        CourseClass courseClass = courseClassRepository.findById(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + classId));

        Account teacher = accountRepository.findById(teacherAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy tài khoản giáo viên"));

        ScheduledSession session = null;
        if (request.getSessionId() != null) {
            session = scheduledSessionRepository.findById(request.getSessionId()).orElse(null);
        }

        List<ClassAttendance> savedList = new ArrayList<>();

        for (StudentAttendanceItemRequest item : request.getRecords()) {
            Account student = accountRepository.findById(item.getStudentId())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy học viên ID: " + item.getStudentId()));

            Optional<ClassAttendance> existingOpt = classAttendanceRepository
                    .findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(classId, item.getStudentId(), request.getSessionOrder());

            ClassAttendance attendance;
            if (existingOpt.isPresent()) {
                attendance = existingOpt.get();
                attendance.setStatus(item.getStatus());
                attendance.setAttendanceDate(request.getAttendanceDate());
                attendance.setNotes(item.getNotes());
                attendance.setRecordedBy(teacher);
                attendance.setScheduledSession(session);
            } else {
                attendance = ClassAttendance.builder()
                        .courseClass(courseClass)
                        .student(student)
                        .scheduledSession(session)
                        .sessionOrder(request.getSessionOrder())
                        .attendanceDate(request.getAttendanceDate())
                        .status(item.getStatus())
                        .notes(item.getNotes())
                        .recordedBy(teacher)
                        .build();
            }

            savedList.add(classAttendanceRepository.save(attendance));
        }

        // Recalculate attendance rate and At-Risk status for all students in this class
        updateClassAttendanceMetricsAndAtRisk(courseClass);

        return savedList.stream().map(this::mapToAttendanceResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClassRosterResponse getClassRoster(Long classId) {
        CourseClass courseClass = courseClassRepository.findById(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + classId));

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);

        List<StudentRosterItemResponse> studentItems = new ArrayList<>();
        double totalRateSum = 0.0;
        long atRiskCount = 0;

        for (CourseEnrollment enrollment : enrollments) {
            Long studentAccountId = enrollment.getAccountId();

            long attendedCount = 0;
            long absentCount = 0;

            if (studentAccountId != null) {
                attendedCount = classAttendanceRepository.countByCourseClassIdAndStudentIdAndStatusAndIsDeletedFalse(
                        classId, studentAccountId, AttendanceStatus.PRESENT);
                attendedCount += classAttendanceRepository.countByCourseClassIdAndStudentIdAndStatusAndIsDeletedFalse(
                        classId, studentAccountId, AttendanceStatus.LATE);

                absentCount = classAttendanceRepository.countByCourseClassIdAndStudentIdAndStatusAndIsDeletedFalse(
                        classId, studentAccountId, AttendanceStatus.ABSENT_UNEXCUSED);
                absentCount += classAttendanceRepository.countByCourseClassIdAndStudentIdAndStatusAndIsDeletedFalse(
                        classId, studentAccountId, AttendanceStatus.ABSENT_EXCUSED);
            }

            boolean isAtRisk = enrollment.getRiskWarningLevel() != RiskWarningLevel.NORMAL
                    || enrollment.getAcademicStatus() == AcademicStatus.AT_RISK;

            if (isAtRisk) {
                atRiskCount++;
            }

            totalRateSum += (enrollment.getAttendanceRate() != null ? enrollment.getAttendanceRate() : 0.0);

            studentItems.add(StudentRosterItemResponse.builder()
                    .enrollmentId(enrollment.getId())
                    .studentId(studentAccountId)
                    .studentName(enrollment.getStudentName())
                    .studentEmail(enrollment.getStudentEmail())
                    .studentPhone(enrollment.getStudentPhone())
                    .entryTestScore(enrollment.getEntryTestScore())
                    .targetScore(enrollment.getTargetScore())
                    .attendanceRate(enrollment.getAttendanceRate())
                    .homeworkCompletionRate(enrollment.getHomeworkCompletionRate())
                    .academicStatus(enrollment.getAcademicStatus())
                    .academicStatusDescription(enrollment.getAcademicStatus() != null ? enrollment.getAcademicStatus().getDescription() : "")
                    .riskWarningLevel(enrollment.getRiskWarningLevel())
                    .riskWarningDescription(enrollment.getRiskWarningLevel() != null ? enrollment.getRiskWarningLevel().getDescription() : "")
                    .riskNotes(enrollment.getRiskNotes())
                    .attendedSessionsCount(attendedCount)
                    .absentSessionsCount(absentCount)
                    .isAtRisk(isAtRisk)
                    .build());
        }

        double averageRate = enrollments.isEmpty() ? 0.0 : Math.round((totalRateSum / enrollments.size()) * 10.0) / 10.0;

        return ClassRosterResponse.builder()
                .classId(courseClass.getId())
                .classCode(courseClass.getClassCode())
                .className(courseClass.getClassName())
                .courseName(courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : "")
                .totalSessions(courseClass.getCourse() != null ? courseClass.getCourse().getTotalSessions() : 24)
                .completedSessions((long) (courseClass.getSchedules() != null ? courseClass.getSchedules().size() : 0))
                .totalStudents(enrollments.size())
                .averageAttendanceRate(averageRate)
                .atRiskCount(atRiskCount)
                .students(studentItems)
                .build();
    }

    @Override
    public void sendWarningAlert(Long classId, Long studentId, SendWarningAlertRequest request) {
        CourseEnrollment enrollment = courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(classId, studentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND, "Không tìm thấy hồ sơ học viên trong lớp"));

        String message = request.getCustomMessage() != null && !request.getCustomMessage().isBlank()
                ? request.getCustomMessage()
                : "Cảnh báo chuyên cần: Tỷ lệ tham gia buổi học của bạn đang ở mức " + enrollment.getAttendanceRate() + "%. Vui lòng liên hệ giáo viên để cải thiện.";

        enrollment.setRiskNotes((enrollment.getRiskNotes() != null ? enrollment.getRiskNotes() + "\n" : "") + "[Cảnh báo gửi lúc " + java.time.LocalDateTime.now() + "]: " + message);
        courseEnrollmentRepository.save(enrollment);

        log.info("Sent warning alert to student {} (email: {}) in class {}: {}", studentId, enrollment.getStudentEmail(), classId, message);
    }

    @Override
    public void updateStudentAcademicStatus(Long classId, Long studentId, AcademicStatus newStatus, String notes) {
        CourseEnrollment enrollment = courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(classId, studentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND, "Không tìm thấy hồ sơ học viên trong lớp"));

        enrollment.setAcademicStatus(newStatus);
        if (notes != null && !notes.isBlank()) {
            enrollment.setRiskNotes((enrollment.getRiskNotes() != null ? enrollment.getRiskNotes() + "\n" : "") + "[Cập nhật trạng thái " + newStatus.getDescription() + "]: " + notes);
        }

        courseEnrollmentRepository.save(enrollment);
    }

    private void updateClassAttendanceMetricsAndAtRisk(CourseClass courseClass) {
        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(courseClass.getId());

        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) continue;

            List<ClassAttendance> attendances = classAttendanceRepository
                    .findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderBySessionOrderAsc(courseClass.getId(), studentId);

            if (attendances.isEmpty()) {
                continue;
            }

            long totalSessionsHeld = attendances.size();
            long attended = attendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT || a.getStatus() == AttendanceStatus.LATE)
                    .count();

            double rate = Math.round((attended * 100.0 / totalSessionsHeld) * 10.0) / 10.0;
            enrollment.setAttendanceRate(rate);

            // Check consecutive unexcused absences
            boolean consecutiveAbsence = false;
            int countConsecutive = 0;
            for (int i = attendances.size() - 1; i >= 0; i--) {
                if (attendances.get(i).getStatus() == AttendanceStatus.ABSENT_UNEXCUSED) {
                    countConsecutive++;
                    if (countConsecutive >= 2) {
                        consecutiveAbsence = true;
                        break;
                    }
                } else {
                    break;
                }
            }

            if (rate < 75.0 || consecutiveAbsence) {
                enrollment.setAcademicStatus(AcademicStatus.AT_RISK);
                enrollment.setRiskWarningLevel(RiskWarningLevel.WARNING_ATTENDANCE);
                enrollment.setRiskNotes("Cảnh báo vắng học: Chuyên cần " + rate + "% hoặc vắng 2 buổi liên tiếp.");
            } else if (enrollment.getRiskWarningLevel() == RiskWarningLevel.WARNING_ATTENDANCE) {
                // Resolved
                enrollment.setAcademicStatus(AcademicStatus.ACTIVE);
                enrollment.setRiskWarningLevel(RiskWarningLevel.NORMAL);
            }

            courseEnrollmentRepository.save(enrollment);
        }
    }

    private AttendanceRecordResponse mapToAttendanceResponse(ClassAttendance entity) {
        String studentName = "";
        String studentEmail = "";
        Long studentId = null;
        if (entity.getStudent() != null) {
            studentId = entity.getStudent().getId();
            studentEmail = entity.getStudent().getEmail();
            studentName = entity.getStudent().getEmail(); // fallback
        }

        Long classId = entity.getCourseClass() != null ? entity.getCourseClass().getId() : null;
        String recordedByName = entity.getRecordedBy() != null ? entity.getRecordedBy().getEmail() : "Hệ thống";

        return AttendanceRecordResponse.builder()
                .id(entity.getId())
                .classId(classId)
                .studentId(studentId)
                .studentName(studentName)
                .studentEmail(studentEmail)
                .sessionOrder(entity.getSessionOrder())
                .attendanceDate(entity.getAttendanceDate())
                .status(entity.getStatus())
                .statusDescription(entity.getStatus() != null ? entity.getStatus().getDescription() : "")
                .notes(entity.getNotes())
                .recordedById(entity.getRecordedBy() != null ? entity.getRecordedBy().getId() : null)
                .recordedByName(recordedByName)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}

