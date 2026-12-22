package com.phungvanlong.trektoeic.attendance.service.impl;

import com.phungvanlong.trektoeic.attendance.dto.response.AtRiskStudentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAuditEntryResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceSessionDataResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassAttendanceItemResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.SessionAttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.StudentRosterItemResponse;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendanceAudit;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceSessionRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceItemRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.StudentAttendanceItemRequest;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceAuditRepository;
import com.phungvanlong.trektoeic.attendance.service.AttendanceService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeMap;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AttendanceServiceImpl implements AttendanceService {

    private final ClassAttendanceRepository classAttendanceRepository;
    private final ClassAttendanceAuditRepository classAttendanceAuditRepository;
    private final CourseClassRepository courseClassRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AccountRepository accountRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final LiveRoomRepository liveRoomRepository;
    private final AttendanceMapper attendanceMapper;

    private static final String CLASS_NOT_FOUND_PREFIX = "Không tìm thấy lớp học với ID: ";
    private static final String TEACHER_NOT_FOUND_MSG = "Không tìm thấy tài khoản giáo viên";
    private static final String STATUS_PRESENT = "PRESENT";
    private static final String STATUS_LATE = "LATE";
    private static final String STATUS_LEFT_EARLY = "LEFT_EARLY";
    private static final String STATUS_EXCUSED = "EXCUSED";
    private static final String STATUS_ABSENT = "ABSENT";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String ATTENDANCE_TYPE_MANUAL = "MANUAL";
    private static final String RISK_SAFE = "SAFE";

    private CourseClass findCourseClassOrThrow(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, CLASS_NOT_FOUND_PREFIX + classId));
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (hasRole(authentication, "TEACHER")
            && !hasRole(authentication, "ADMIN")
            && !hasRole(authentication, "ACADEMIC")
            && !Objects.equals(courseClass.getTeacherId(), SecurityUtils.getCurrentUserId())) {
            throw new AccessDeniedException("You are not assigned to this class");
        }
        return courseClass;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }

    private void validateEnrolledStudents(Long classId, List<Long> studentIds) {
        Set<Long> enrolledIds = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId).stream()
            .map(CourseEnrollment::getAccountId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (studentIds.stream().anyMatch(studentId -> !enrolledIds.contains(studentId))) {
            throw new AppException(ErrorCode.ENROLLMENT_NOT_FOUND, "Có học viên không thuộc lớp học này");
        }
    }

    private Account findTeacherOrThrow(Long teacherAccountId) {
        return accountRepository.findById(teacherAccountId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, TEACHER_NOT_FOUND_MSG));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getSessionAttendance(Long classId, Integer sessionOrder) {
        findCourseClassOrThrow(classId);

        return classAttendanceRepository.findByCourseClassIdAndSessionOrderAndIsDeletedFalse(classId, sessionOrder)
            .stream()
            .map(this::mapToAttendanceResponse)
            .toList();
    }

    @Override
    public List<AttendanceRecordResponse> recordAttendance(Long classId, Long teacherAccountId, RecordAttendanceRequest request) {
        CourseClass courseClass = findCourseClassOrThrow(classId);
        Account teacher = findTeacherOrThrow(teacherAccountId);

        ScheduledSession session = null;
        if (request.getSessionId() != null) {
            session = scheduledSessionRepository.findById(request.getSessionId()).orElse(null);
        }

        List<Long> studentIds = request.getRecords().stream()
            .map(StudentAttendanceItemRequest::getStudentId)
            .distinct()
            .toList();
        validateEnrolledStudents(classId, studentIds);
        Map<Long, Account> studentMap = accountRepository.findAllById(studentIds).stream()
            .collect(Collectors.toMap(Account::getId, s -> s));

        Map<Long, ClassAttendance> existingAttendanceMap = classAttendanceRepository
            .findByCourseClassIdAndSessionOrderAndIsDeletedFalse(classId, request.getSessionOrder())
            .stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.toMap(a -> a.getStudent().getId(), a -> a, (k1, k2) -> k1));

        List<ClassAttendance> savedList = new ArrayList<>();
        List<ClassAttendanceAudit> auditEntriesToSave = new ArrayList<>();

        for (StudentAttendanceItemRequest item : request.getRecords()) {
            Account student = studentMap.get(item.getStudentId());
            if (student == null) {
                student = accountRepository.findById(item.getStudentId())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy học viên ID: " + item.getStudentId()));
            }

            ClassAttendance existingAttendance = existingAttendanceMap.get(item.getStudentId());
            ClassAttendance attendance;
            String previousStatus = null;
            String previousNote = null;
            String action;
            if (existingAttendance != null) {
                attendance = existingAttendance;
                previousStatus = existingAttendance.getStatus() == null ? null : existingAttendance.getStatus().name();
                previousNote = existingAttendance.getNotes();
                if (existingAttendance.getStatus() == item.getStatus() && Objects.equals(previousNote, item.getNotes())) {
                    continue;
                }
                action = "UPDATED";
                attendance.setStatus(item.getStatus());
                attendance.setAttendanceDate(request.getAttendanceDate());
                attendance.setNotes(item.getNotes());
                attendance.setRecordedBy(teacher);
                attendance.setScheduledSession(session);
            } else {
                action = "CREATED";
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

            savedList.add(attendance);
            auditEntriesToSave.add(ClassAttendanceAudit.builder()
                .attendance(attendance)
                .courseClass(courseClass)
                .student(student)
                .actor(teacher)
                .sessionOrder(request.getSessionOrder())
                .action(action)
                .previousStatus(previousStatus)
                .newStatus(item.getStatus().name())
                .previousNotes(previousNote)
                .newNotes(item.getNotes())
                .build());
        }

        if (!savedList.isEmpty()) {
            savedList = classAttendanceRepository.saveAll(savedList);
            classAttendanceAuditRepository.saveAll(auditEntriesToSave);
        }

        // Recalculate attendance rate and At-Risk status for all students in this class
        updateClassAttendanceMetricsAndAtRisk(courseClass);

        return savedList.stream().map(this::mapToAttendanceResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassRosterResponse getClassRoster(Long classId) {
        CourseClass courseClass = findCourseClassOrThrow(classId);

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);

        List<ClassAttendance> allAttendances = classAttendanceRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(classId);
        Map<Long, List<ClassAttendance>> attendanceByStudent = allAttendances.stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        List<StudentRosterItemResponse> studentItems = new ArrayList<>();
        double totalRateSum = 0.0;
        long atRiskCount = 0;

        for (CourseEnrollment enrollment : enrollments) {
            Long studentAccountId = enrollment.getAccountId();

            long attendedCount = 0;
            long absentCount = 0;

            if (studentAccountId != null) {
                List<ClassAttendance> studentAttendances = attendanceByStudent.getOrDefault(studentAccountId, Collections.emptyList());
                attendedCount = studentAttendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.LEFT_EARLY)
                    .count();
                absentCount = studentAttendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.ABSENT_UNEXCUSED
                        || a.getStatus() == AttendanceStatus.ABSENT_EXCUSED)
                    .count();
            }

            boolean isAtRisk = enrollment.getRiskWarningLevel() != RiskWarningLevel.NORMAL
                || enrollment.getAcademicStatus() == AcademicStatus.AT_RISK;

            if (isAtRisk) {
                atRiskCount++;
            }

            totalRateSum += (enrollment.getAttendanceRate() != null ? enrollment.getAttendanceRate() : 0.0);

            studentItems.add(attendanceMapper.toStudentRosterItem(enrollment, studentAccountId,
                attendedCount, absentCount, isAtRisk));
        }

        double averageRate = enrollments.isEmpty() ? 0.0 : Math.round((totalRateSum / enrollments.size()) * 10.0) / 10.0;

        int totalSessions = courseClass.getCourse() != null && courseClass.getCourse().getTotalSessions() != null
            ? courseClass.getCourse().getTotalSessions() : 24;
        long completedSessions = courseClass.getSchedules() != null ? courseClass.getSchedules().size() : 0L;
        return attendanceMapper.toClassRosterResponse(courseClass, totalSessions, completedSessions,
            enrollments.size(), averageRate, atRiskCount, studentItems);
    }

    @Override
    public void sendWarningAlert(Long classId, Long studentId, SendWarningAlertRequest request) {
        findCourseClassOrThrow(classId);
        CourseEnrollment enrollment = courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(classId, studentId)
            .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND, "Không tìm thấy hồ sơ học viên trong lớp"));

        String message = request.getCustomMessage() != null && !request.getCustomMessage().isBlank()
            ? request.getCustomMessage()
            : "Cảnh báo chuyên cần: Tỷ lệ tham gia buổi học của bạn đang ở mức " + enrollment.getAttendanceRate() + "%. Vui lòng liên hệ giáo viên để cải thiện.";

        enrollment.setRiskNotes((enrollment.getRiskNotes() != null ? enrollment.getRiskNotes() + "\n" : "") + "[Cảnh báo gửi lúc " + LocalDateTime.now() + "]: " + message);
        courseEnrollmentRepository.save(enrollment);

        log.info("Sent warning alert to student {} (email: {}) in class {}: {}", studentId, enrollment.getStudentEmail(), classId, message);
    }

    @Override
    public void updateStudentAcademicStatus(Long classId, Long studentId, AcademicStatus newStatus, String notes) {
        findCourseClassOrThrow(classId);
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
        if (enrollments.isEmpty()) {
            return;
        }

        List<ClassAttendance> allAttendances = classAttendanceRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(courseClass.getId());
        Map<Long, List<ClassAttendance>> attendancesByStudent = allAttendances.stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        List<CourseEnrollment> updatedEnrollments = new ArrayList<>();

        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) continue;

            List<ClassAttendance> attendances = attendancesByStudent.get(studentId);
            if (attendances == null || attendances.isEmpty()) {
                continue;
            }

            long totalSessionsHeld = attendances.size();
            long attended = attendances.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                    || a.getStatus() == AttendanceStatus.LATE
                    || a.getStatus() == AttendanceStatus.LEFT_EARLY)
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

            updatedEnrollments.add(enrollment);
        }

        if (!updatedEnrollments.isEmpty()) {
            courseEnrollmentRepository.saveAll(updatedEnrollments);
        }
    }

    private AttendanceRecordResponse mapToAttendanceResponse(ClassAttendance entity) {
        return attendanceMapper.toAttendanceResponse(entity);
    }

    private String resolveDisplayStatus(ClassAttendance att, boolean liveSessionStarted) {
        if (att == null || att.getStatus() == null) {
            return liveSessionStarted ? STATUS_ABSENT : STATUS_PRESENT;
        }
        return switch (att.getStatus()) {
            case PRESENT -> STATUS_PRESENT;
            case LATE -> STATUS_LATE;
            case LEFT_EARLY -> STATUS_LEFT_EARLY;
            case ABSENT_EXCUSED -> STATUS_EXCUSED;
            case ABSENT_UNEXCUSED -> STATUS_ABSENT;
        };
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSessionDataResponse getAttendanceSessionData(Long classId, Integer sessionNumber) {
        findCourseClassOrThrow(classId);
        boolean liveSessionStarted = scheduledSessionRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId).stream()
            .filter(session -> session.getSessionNumber().equals(sessionNumber))
            .anyMatch(session -> liveRoomRepository.existsBySessionId(session.getId()));

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);
        if (enrollments.isEmpty()) {
            enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        }

        List<ClassAttendance> existingAttendances = classAttendanceRepository.findByCourseClassIdAndSessionOrderAndIsDeletedFalse(classId, sessionNumber);
        Map<Long, ClassAttendance> attendanceMap = existingAttendances.stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.toMap(a -> a.getStudent().getId(), a -> a, (k1, k2) -> k1));

        List<ClassAttendanceItemResponse> items = new ArrayList<>();
        int present = 0;
        int absent = 0;
        int excused = 0;
        int late = 0;

        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) {
                continue;
            }

            ClassAttendance att = attendanceMap.get(studentId);
            String statusStr = resolveDisplayStatus(att, liveSessionStarted);
            String note = att != null ? att.getNotes() : null;
            LocalDateTime markedAt = att != null ? (att.getUpdatedAt() != null ? att.getUpdatedAt() : att.getCreatedAt()) : null;
            Long recordId = att != null ? att.getId() : null;
            String attendanceType = (att != null && att.getAttendanceType() != null)
                ? att.getAttendanceType() : (liveSessionStarted ? "ONLINE" : ATTENDANCE_TYPE_MANUAL);

            switch (statusStr) {
                case STATUS_PRESENT -> present++;
                case STATUS_LATE, STATUS_LEFT_EARLY -> late++;
                case STATUS_EXCUSED -> excused++;
                case STATUS_ABSENT -> absent++;
                default -> present++;
            }

            items.add(attendanceMapper.toClassAttendanceItem(recordId, classId, sessionNumber, studentId,
                enrollment.getStudentName(), enrollment.getStudentEmail(), statusStr,
                attendanceType, note, markedAt));
        }

        return attendanceMapper.toSessionData(classId, sessionNumber, items, present, absent, excused, late);
    }

    private AttendanceStatus parseAttendanceStatus(String rawStatus) {
        String st = rawStatus != null ? rawStatus.trim().toUpperCase(Locale.ROOT) : STATUS_PRESENT;
        return switch (st) {
            case STATUS_LATE -> AttendanceStatus.LATE;
            case STATUS_LEFT_EARLY -> AttendanceStatus.LEFT_EARLY;
            case STATUS_EXCUSED, "ABSENT_EXCUSED" -> AttendanceStatus.ABSENT_EXCUSED;
            case STATUS_ABSENT, "ABSENT_UNEXCUSED" -> AttendanceStatus.ABSENT_UNEXCUSED;
            default -> AttendanceStatus.PRESENT;
        };
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceAuditEntryResponse> getAttendanceAuditHistory(Long classId, Integer sessionNumber) {
        findCourseClassOrThrow(classId);
        return classAttendanceAuditRepository.findSessionHistory(classId, sessionNumber).stream()
            .map(this::toAttendanceAuditEntry)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Integer> getMarkedAttendanceSessionNumbers(Long classId) {
        findCourseClassOrThrow(classId);
        return classAttendanceRepository.findMarkedSessionNumbers(classId);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceOverviewResponse getAttendanceOverview(Long classId) {
        findCourseClassOrThrow(classId);

        List<CourseEnrollment> enrollments = courseEnrollmentRepository
            .findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);
        if (enrollments.isEmpty()) {
            enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        }
        int totalStudents = (int) enrollments.stream()
            .map(CourseEnrollment::getAccountId)
            .filter(Objects::nonNull)
            .distinct()
            .count();

        Map<Integer, ScheduledSession> scheduledSessions = new TreeMap<>();
        scheduledSessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId)
            .stream()
            .filter(session -> session.getStatus() != com.phungvanlong.trektoeic.schedule.enums.SessionStatus.CANCELLED)
            .forEach(session -> scheduledSessions.put(session.getSessionNumber(), session));

        Map<Integer, List<ClassAttendance>> attendancesBySession = classAttendanceRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(classId)
            .stream()
            .filter(attendance -> attendance.getSessionOrder() != null)
            .collect(Collectors.groupingBy(ClassAttendance::getSessionOrder));

        TreeMap<Integer, Boolean> sessionNumbers = new TreeMap<>();
        scheduledSessions.keySet().forEach(number -> sessionNumbers.put(number, Boolean.TRUE));
        attendancesBySession.keySet().forEach(number -> sessionNumbers.put(number, Boolean.TRUE));

        int totalPresent = 0;
        int totalLate = 0;
        int totalAbsent = 0;
        int totalExcused = 0;
        int markedSessions = 0;
        double attendanceRateSum = 0;
        List<SessionAttendanceOverviewResponse> sessionSummaries = new ArrayList<>();

        for (Integer sessionNumber : sessionNumbers.keySet()) {
            List<ClassAttendance> records = attendancesBySession.getOrDefault(sessionNumber, Collections.emptyList());
            int present = 0;
            int late = 0;
            int absent = 0;
            int excused = 0;
            for (ClassAttendance record : records) {
                AttendanceStatus status = record.getStatus();
                if (status == AttendanceStatus.PRESENT) present++;
                else if (status == AttendanceStatus.LATE || status == AttendanceStatus.LEFT_EARLY) late++;
                else if (status == AttendanceStatus.ABSENT_EXCUSED) excused++;
                else if (status == AttendanceStatus.ABSENT_UNEXCUSED) absent++;
            }

            boolean attendanceMarked = !records.isEmpty();
            double attendanceRate = totalStudents > 0 && attendanceMarked
                ? Math.round(((present + late) * 100.0 / totalStudents) * 10.0) / 10.0
                : 0.0;
            if (attendanceMarked) {
                markedSessions++;
                attendanceRateSum += attendanceRate;
            }
            totalPresent += present;
            totalLate += late;
            totalAbsent += absent;
            totalExcused += excused;

            ScheduledSession scheduled = scheduledSessions.get(sessionNumber);
            LocalDate sessionDate = scheduled != null
                ? scheduled.getSessionDate()
                : records.stream().map(ClassAttendance::getAttendanceDate).filter(Objects::nonNull).findFirst().orElse(null);
            sessionSummaries.add(attendanceMapper.toSessionOverview(sessionNumber, sessionDate, totalStudents,
                records.size(), present, late, absent, excused, attendanceRate, attendanceMarked));
        }

        double averageRate = markedSessions == 0 ? 0.0 : Math.round(attendanceRateSum / markedSessions * 10.0) / 10.0;
        return attendanceMapper.toAttendanceOverview(classId, totalStudents, sessionNumbers.size(), markedSessions,
            totalPresent, totalLate, totalAbsent, totalExcused, averageRate, sessionSummaries);
    }

    private AttendanceAuditEntryResponse toAttendanceAuditEntry(ClassAttendanceAudit audit) {
        Account student = audit.getStudent();
        Account actor = audit.getActor();
        String studentName = student.getUserProfile() != null
            ? student.getUserProfile().getFullName()
            : student.getEmail();
        String actorName = actor == null ? null
            : actor.getUserProfile() != null ? actor.getUserProfile().getFullName() : actor.getEmail();
        return attendanceMapper.toAuditEntry(audit, studentName, actorName);
    }

    @Override
    public AttendanceSessionDataResponse recordSessionAttendance(Long classId, Long teacherAccountId, RecordAttendanceSessionRequest request) {
        CourseClass courseClass = findCourseClassOrThrow(classId);
        Account teacher = findTeacherOrThrow(teacherAccountId);

        ScheduledSession session = scheduledSessionRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId)
            .stream()
            .filter(s -> s.getSessionNumber().equals(request.getSessionNumber()))
            .findFirst()
            .orElse(null);

        LocalDate attDate = session != null ? session.getSessionDate() : LocalDate.now();

        if (request.getAttendances() != null && !request.getAttendances().isEmpty()) {
            List<Long> studentIds = request.getAttendances().stream()
                .map(RecordAttendanceItemRequest::getStudentId)
                .distinct()
                .toList();
            validateEnrolledStudents(classId, studentIds);
            Map<Long, Account> studentMap = accountRepository.findAllById(studentIds).stream()
                .collect(Collectors.toMap(Account::getId, s -> s));

            Map<Long, ClassAttendance> existingMap = classAttendanceRepository
                .findByCourseClassIdAndSessionOrderAndIsDeletedFalse(classId, request.getSessionNumber())
                .stream()
                .filter(a -> a.getStudent() != null)
                .collect(Collectors.toMap(a -> a.getStudent().getId(), a -> a, (k1, k2) -> k1));

            List<ClassAttendance> attendancesToSave = new ArrayList<>();
            List<ClassAttendanceAudit> auditEntriesToSave = new ArrayList<>();

            for (RecordAttendanceItemRequest item : request.getAttendances()) {
                Account student = studentMap.get(item.getStudentId());
                if (student == null) {
                    student = accountRepository.findById(item.getStudentId())
                        .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy học viên ID: " + item.getStudentId()));
                }

                AttendanceStatus backendStatus = parseAttendanceStatus(item.getStatus());

                ClassAttendance existingAttendance = existingMap.get(item.getStudentId());
                ClassAttendance attendance;
                String previousStatus = null;
                String previousNote = null;
                String action;
                if (existingAttendance != null) {
                    attendance = existingAttendance;
                    previousStatus = existingAttendance.getStatus() == null ? null : existingAttendance.getStatus().name();
                    previousNote = existingAttendance.getNotes();
                    if (existingAttendance.getStatus() == backendStatus && Objects.equals(previousNote, item.getNote())) {
                        continue;
                    }
                    action = "UPDATED";
                    attendance.setStatus(backendStatus);
                    attendance.setAttendanceType(ATTENDANCE_TYPE_MANUAL);
                    attendance.setAttendanceDate(attDate);
                    attendance.setNotes(item.getNote());
                    attendance.setRecordedBy(teacher);
                    if (session != null) {
                        attendance.setScheduledSession(session);
                    }
                } else {
                    action = "CREATED";
                    attendance = ClassAttendance.builder()
                        .courseClass(courseClass)
                        .student(student)
                        .scheduledSession(session)
                        .sessionOrder(request.getSessionNumber())
                        .attendanceDate(attDate)
                        .status(backendStatus)
                        .notes(item.getNote())
                        .recordedBy(teacher)
                        .build();
                }
                attendancesToSave.add(attendance);
                auditEntriesToSave.add(ClassAttendanceAudit.builder()
                    .attendance(attendance)
                    .courseClass(courseClass)
                    .student(student)
                    .actor(teacher)
                    .sessionOrder(request.getSessionNumber())
                    .action(action)
                    .previousStatus(previousStatus)
                    .newStatus(backendStatus.name())
                    .previousNotes(previousNote)
                    .newNotes(item.getNote())
                    .build());
            }
            if (!attendancesToSave.isEmpty()) {
                classAttendanceRepository.saveAll(attendancesToSave);
                classAttendanceAuditRepository.saveAll(auditEntriesToSave);
            }
        }

        updateClassAttendanceMetricsAndAtRisk(courseClass);

        return getAttendanceSessionData(classId, request.getSessionNumber());
    }

    private int[] countAbsences(List<ClassAttendance> attendances) {
        int totalAbsences = 0;
        int consecutiveAbsences = 0;
        boolean streakActive = true;

        for (int i = attendances.size() - 1; i >= 0; i--) {
            ClassAttendance att = attendances.get(i);
            boolean isAbsent = (att.getStatus() == AttendanceStatus.ABSENT_UNEXCUSED || att.getStatus() == AttendanceStatus.ABSENT_EXCUSED);
            if (isAbsent) {
                totalAbsences++;
                if (streakActive) {
                    consecutiveAbsences++;
                }
            } else {
                streakActive = false;
            }
        }
        return new int[]{totalAbsences, consecutiveAbsences};
    }

    private String evaluateRiskLevel(CourseEnrollment enrollment, int consecutiveAbsences, double rate) {
        if (enrollment.getRiskWarningLevel() == RiskWarningLevel.CRITICAL || consecutiveAbsences >= 3) {
            return "CRITICAL";
        } else if (enrollment.getRiskWarningLevel() == RiskWarningLevel.WARNING_ATTENDANCE || consecutiveAbsences >= 2 || rate < 75.0) {
            return "HIGH";
        } else if (consecutiveAbsences == 1 || rate < 85.0) {
            return "MEDIUM";
        }
        return RISK_SAFE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AtRiskStudentResponse> getAtRiskStudents(Long classId) {
        CourseClass courseClass = findCourseClassOrThrow(classId);

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);
        if (enrollments.isEmpty()) {
            enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        }

        List<ClassAttendance> allAttendances = classAttendanceRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(classId);
        Map<Long, List<ClassAttendance>> attendancesByStudent = allAttendances.stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        List<AtRiskStudentResponse> result = new ArrayList<>();

        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) {
                continue;
            }

            List<ClassAttendance> attendances = attendancesByStudent.getOrDefault(studentId, Collections.emptyList());

            int[] absenceStats = countAbsences(attendances);
            int totalAbsences = absenceStats[0];
            int consecutiveAbsences = absenceStats[1];

            double rate = enrollment.getAttendanceRate() != null ? enrollment.getAttendanceRate() : 100.0;
            String riskLevel = evaluateRiskLevel(enrollment, consecutiveAbsences, rate);

            if (RISK_SAFE.equals(riskLevel)) {
                continue;
            }

            String academicStatusStr = enrollment.getAcademicStatus() != null ? enrollment.getAcademicStatus().name() : STATUS_ACTIVE;
            boolean isLocked = (enrollment.getAcademicStatus() == AcademicStatus.SUSPENDED || enrollment.getAcademicStatus() == AcademicStatus.DROPPED);

            result.add(attendanceMapper.toAtRiskStudentResponse(enrollment, studentId, classId,
                courseClass.getClassCode(), courseClass.getClassName(), rate, consecutiveAbsences,
                totalAbsences, academicStatusStr, riskLevel, isLocked,
                isLocked ? enrollment.getUpdatedAt() : null));
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportAttendanceCsv(Long classId) {
        CourseClass courseClass = findCourseClassOrThrow(classId);

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);
        if (enrollments.isEmpty()) {
            enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        }

        List<ClassAttendance> allAttendances = classAttendanceRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(classId);
        Map<Long, List<ClassAttendance>> attendancesByStudent = allAttendances.stream()
            .filter(a -> a.getStudent() != null)
            .collect(Collectors.groupingBy(a -> a.getStudent().getId()));

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("STT,Mã Học Viên,Họ và Tên,Email,Số Điện Thoại,Điểm Đầu Vào,Điểm Mục Tiêu,Tỷ Lệ Chuyên Cần (%),Buổi Có Mặt,Buổi Vắng,Trạng Thái Nguy Cơ,Ghi Chú\n");

        int stt = 1;
        for (CourseEnrollment e : enrollments) {
            Long studentId = e.getAccountId();
            long attended = 0;
            long absent = 0;
            if (studentId != null) {
                List<ClassAttendance> studentAttendances = attendancesByStudent.getOrDefault(studentId, Collections.emptyList());
                attended = studentAttendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.LEFT_EARLY)
                    .count();
                absent = studentAttendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.ABSENT_UNEXCUSED
                        || a.getStatus() == AttendanceStatus.ABSENT_EXCUSED)
                    .count();
            }

            sb.append(stt++).append(",");
            sb.append("HV").append(studentId != null ? studentId : e.getId()).append(",");
            sb.append("\"").append(e.getStudentName() != null ? e.getStudentName().replace("\"", "\"\"") : "").append("\",");
            sb.append(e.getStudentEmail() != null ? e.getStudentEmail() : "").append(",");
            sb.append(e.getStudentPhone() != null ? e.getStudentPhone() : "").append(",");
            sb.append(e.getEntryTestScore() != null ? e.getEntryTestScore() : "").append(",");
            sb.append(e.getTargetScore() != null ? e.getTargetScore() : "").append(",");
            sb.append(String.format(Locale.US, "%.1f", e.getAttendanceRate() != null ? e.getAttendanceRate() : 0.0)).append("%,");
            sb.append(attended).append(",");
            sb.append(absent).append(",");
            sb.append(e.getRiskWarningLevel() != null ? e.getRiskWarningLevel().getDescription() : "Bình thường").append(",");
            sb.append("\"").append(e.getRiskNotes() != null ? e.getRiskNotes().replace("\"", "\"\"") : "").append("\"\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}
