package com.phungvanlong.trektoeic.attendance.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckInRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckOutRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SubmitAdjustmentRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.*;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceAdjustmentRepository;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.attendance.repository.TeachingShiftRepository;
import com.phungvanlong.trektoeic.attendance.service.TeacherAttendanceAuthService;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnAssertionResult;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnCredentialRepository;
import com.phungvanlong.trektoeic.webauthn.service.WebAuthnService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeacherAttendanceAuthServiceImpl implements TeacherAttendanceAuthService {

    private final TeachingShiftRepository shiftRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceAdjustmentRepository adjustmentRepository;
    private final WebAuthnCredentialRepository credentialRepository;
    private final AccountRepository accountRepository;
    private final WebAuthnService webAuthnService;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final CampusRepository campusRepository;
    private final AttendanceMapper attendanceMapper;

    @Override
    @Transactional
    public List<TeachingShiftResponse> getTodayShifts(Long teacherId) {
        syncShiftsFromScheduledSessions(teacherId, LocalDate.now());

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);

        List<TeachingShift> shifts = shiftRepository
                .findByTeacherIdAndScheduledStartTimeBetweenAndIsDeletedFalseOrderByScheduledStartTimeAsc(
                        teacherId, startOfDay, endOfDay
                );

        return shifts.stream()
                .map(this::mapToShiftResponse)
                .collect(Collectors.toList());
    }

    private synchronized void syncShiftsFromScheduledSessions(Long teacherId, LocalDate date) {
        List<ScheduledSession> sessions = scheduledSessionRepository.findTeacherSessionsBetween(teacherId, date, date);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        for (ScheduledSession session : sessions) {
            if (session.isDeleted() || session.getStatus() == SessionStatus.CANCELLED) {
                continue;
            }
            if (shiftRepository.existsByClassSessionIdAndIsDeletedFalse(session.getId())) {
                continue;
            }

            CampusEntity campus = resolveCampusForSession(session);
            if (campus == null) {
                log.warn("Cannot auto-sync TeachingShift for session id={}: No active campus found", session.getId());
                continue;
            }

            try {
                TeachingShift shift = buildTeachingShift(session, teacherId, campus);
                shiftRepository.save(shift);
                log.info("Auto-synced TeachingShift code={} for session id={}", shift.getShiftCode(), session.getId());
            } catch (Exception e) {
                log.warn("Could not save auto-synced shift for session id={}: {}", session.getId(), e.getMessage());
            }
        }
    }

    private CampusEntity resolveCampusForSession(ScheduledSession session) {
        CampusEntity campus = null;
        if (session.getClassroom() != null && session.getClassroom().getCampus() != null) {
            campus = campusRepository.findByCodeAndIsDeletedFalse(session.getClassroom().getCampus()).orElse(null);
        }
        if (campus == null) {
            campus = campusRepository.findByIsDeletedFalseOrderByNameAsc().stream().findFirst().orElse(null);
        }
        return campus;
    }

    private TeachingShift buildTeachingShift(ScheduledSession session, Long teacherId, CampusEntity campus) {
        String roomName = (session.getClassroom() != null && session.getClassroom().getCode() != null)
                ? session.getClassroom().getCode()
                : "Phòng học";

        LocalDateTime startTime = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        LocalDateTime endTime = LocalDateTime.of(session.getSessionDate(), session.getEndTime());
        String shiftCode = String.format("SFT-%s-%d-%d",
                session.getSessionDate().format(DateTimeFormatter.BASIC_ISO_DATE),
                teacherId,
                session.getId());

        return TeachingShift.builder()
                .shiftCode(shiftCode)
                .classSession(session)
                .teacher(session.getTeacher())
                .campus(campus)
                .roomName(roomName)
                .scheduledStartTime(startTime)
                .scheduledEndTime(endTime)
                .shiftType(ShiftType.OFFLINE)
                .shiftStatus(ShiftStatus.SCHEDULED)
                .isDeleted(false)
                .build();
    }

    @Override
    @Transactional
    public AttendanceRecordDetailResponse checkIn(Long teacherId, CheckInRequest request, String clientIp) {
        Account teacher = findAccountOrThrow(teacherId);
        TeachingShift shift = shiftRepository.findByIdAndTeacherIdWithLock(request.getShiftId(), teacherId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_SHIFT_NOT_FOUND));

        LocalDateTime now = LocalDateTime.now();

        validateCheckInTime(shift, now);

        // Check if already checked in
        Optional<AttendanceRecord> existingOpt = attendanceRecordRepository.findByShiftId(shift.getId());
        if (existingOpt.isPresent() && existingOpt.get().getCheckInTime() != null) {
            throw new AppException(ErrorCode.ATTENDANCE_ALREADY_CHECKED_IN);
        }

        // 2. WebAuthn Passkey Verification via Yubico Server
        WebAuthnAssertionResult assertionResult = webAuthnService.finishAssertion(teacherId, request.getCredentialJson());
        if (!assertionResult.isUserVerified()) {
            throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
        }
        WebAuthnCredential credential = credentialRepository.findById(assertionResult.getCredentialDbId())
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));

        // 3. GPS Geofencing (Haversine formula)
        CampusEntity campus = shift.getCampus();
        double distanceMeters = validateGeofence(campus, request.getLatitude(), request.getLongitude(), teacherId);
        GpsStatus gpsStatus = GpsStatus.IN_RANGE;

        // 4. Network IP Validation
        NetworkStatus networkStatus = validateNetworkIp(campus, clientIp, teacherId);

        // 5. Attendance Service Evaluation (Đúng giờ / Đi muộn)
        AttendanceRecordStatus status = now.isAfter(shift.getScheduledStartTime().plusMinutes(5))
                ? AttendanceRecordStatus.LATE
                : AttendanceRecordStatus.VALID;

        AttendanceRecord record = existingOpt.orElseGet(() -> AttendanceRecord.builder()
                .shift(shift)
                .teacher(teacher)
                .campus(campus)
                .build());

        record.setCheckInTime(now);
        record.setCheckInLat(request.getLatitude());
        record.setCheckInLng(request.getLongitude());
        record.setCheckInDistanceMeters(distanceMeters);
        record.setCheckInIp(clientIp);
        record.setCheckInCredential(credential);
        record.setCheckInUserVerified(true);
        record.setGpsStatus(gpsStatus);
        record.setNetworkStatus(networkStatus);
        record.setAttendanceStatus(status);

        shift.setShiftStatus(ShiftStatus.IN_PROGRESS);
        shiftRepository.save(shift);

        AttendanceRecord saved = attendanceRecordRepository.save(record);
        log.info("Teacher {} checked in for shift {} successfully at {}. Status: {}", teacherId, shift.getId(), now, status);
        return mapToRecordDetailResponse(saved);
    }

    private void validateCheckInTime(TeachingShift shift, LocalDateTime now) {
        if (now.isBefore(shift.getScheduledStartTime().minusMinutes(30))
                || now.isAfter(shift.getScheduledStartTime().plusMinutes(45))) {
            throw new AppException(ErrorCode.ATTENDANCE_TIME_NOT_ALLOWED);
        }
    }

    private double validateGeofence(CampusEntity campus, Double latitude, Double longitude, Long teacherId) {
        if (campus == null || campus.getLatitude() == null || campus.getLongitude() == null) {
            return 0.0;
        }
        double distanceMeters = calculateHaversineDistance(
                latitude, longitude,
                campus.getLatitude(), campus.getLongitude()
        );
        int allowedRadius = (campus.getGeofenceRadiusMeters() != null)
                ? campus.getGeofenceRadiusMeters()
                : 50;

        if (distanceMeters > allowedRadius) {
            log.warn("Teacher {} outside geofence: dist={}m, allowed={}m", teacherId, distanceMeters, allowedRadius);
            throw new AppException(ErrorCode.ATTENDANCE_OUT_OF_GEOFENCE);
        }
        return distanceMeters;
    }

    private NetworkStatus validateNetworkIp(CampusEntity campus, String clientIp, Long teacherId) {
        if (campus == null || !Boolean.TRUE.equals(campus.getIsNetworkEnforced())) {
            return NetworkStatus.SKIPPED;
        }
        if (campus.getAllowedIpRanges() == null || campus.getAllowedIpRanges().isBlank()) {
            return NetworkStatus.SKIPPED;
        }
        boolean ipMatched = checkIpInAllowedRanges(clientIp, campus.getAllowedIpRanges());
        if (!ipMatched) {
            log.warn("Teacher {} network validation failed: clientIp={}, allowed={}", teacherId, clientIp, campus.getAllowedIpRanges());
            throw new AppException(ErrorCode.ATTENDANCE_NETWORK_INVALID);
        }
        return NetworkStatus.MATCHED;
    }

    @Override
    @Transactional
    public AttendanceRecordDetailResponse checkOut(Long teacherId, CheckOutRequest request, String clientIp) {
        TeachingShift shift = shiftRepository.findByIdAndTeacherIdWithLock(request.getShiftId(), teacherId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_SHIFT_NOT_FOUND));

        AttendanceRecord record = attendanceRecordRepository.findByShiftId(shift.getId())
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_NOT_CHECKED_IN));

        if (record.getCheckInTime() == null) {
            throw new AppException(ErrorCode.ATTENDANCE_NOT_CHECKED_IN);
        }
        if (record.getCheckOutTime() != null) {
            throw new AppException(ErrorCode.ATTENDANCE_ALREADY_CHECKED_OUT);
        }

        LocalDateTime now = LocalDateTime.now();

        // WebAuthn Passkey Verification
        WebAuthnAssertionResult assertionResult = webAuthnService.finishAssertion(teacherId, request.getCredentialJson());
        if (!assertionResult.isUserVerified()) {
            throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
        }
        WebAuthnCredential credential = credentialRepository.findById(assertionResult.getCredentialDbId())
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));

        // GPS Geofence Check
        CampusEntity campus = shift.getCampus();
        double distanceMeters = validateGeofence(campus, request.getLatitude(), request.getLongitude(), teacherId);

        // Calculate actual teaching hours
        Duration duration = Duration.between(record.getCheckInTime(), now);
        double hours = Math.max(0.0, duration.toMinutes() / 60.0);
        BigDecimal actualHours = BigDecimal.valueOf(hours).setScale(2, RoundingMode.HALF_UP);

        record.setCheckOutTime(now);
        record.setCheckOutLat(request.getLatitude());
        record.setCheckOutLng(request.getLongitude());
        record.setCheckOutDistanceMeters(distanceMeters);
        record.setCheckOutIp(clientIp);
        record.setCheckOutCredential(credential);
        record.setActualTeachingHours(actualHours);

        // Check early departure without erasing prior late status
        if (now.isBefore(shift.getScheduledEndTime().minusMinutes(15))) {
            if (record.getAttendanceStatus() == AttendanceRecordStatus.LATE) {
                String existingNote = record.getNote() != null ? record.getNote() + " | " : "";
                record.setNote(existingNote + "[Giảng viên đi muộn và về sớm trước 15 phút]");
            } else {
                record.setAttendanceStatus(AttendanceRecordStatus.EARLY_DEPARTURE);
            }
        }
        shift.setShiftStatus(ShiftStatus.COMPLETED);
        shiftRepository.save(shift);

        AttendanceRecord saved = attendanceRecordRepository.save(record);
        log.info("Teacher {} checked out for shift {} successfully at {}. Duration: {} hrs", teacherId, shift.getId(), now, actualHours);
        return mapToRecordDetailResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordDetailResponse> getAttendanceHistory(Long teacherId, Integer year, Integer month) {
        LocalDate startMonth = (year != null && month != null)
                ? LocalDate.of(year, month, 1)
                : LocalDate.now().withDayOfMonth(1);
        LocalDateTime fromTime = startMonth.atStartOfDay();
        LocalDateTime toTime = startMonth.plusMonths(1).atStartOfDay();

        List<AttendanceRecord> records = attendanceRecordRepository
                .findByTeacherIdAndCheckInTimeBetweenOrderByCheckInTimeDesc(teacherId, fromTime, toTime);

        return records.stream()
                .map(this::mapToRecordDetailResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AttendanceAdjustmentResponse submitAdjustment(Long teacherId, SubmitAdjustmentRequest request) {
        Account teacher = findAccountOrThrow(teacherId);
        AttendanceRecord attendance = attendanceRecordRepository.findById(request.getAttendanceId())
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_SHIFT_NOT_FOUND));
        TeachingShift shift = shiftRepository.findById(request.getShiftId())
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_SHIFT_NOT_FOUND));

        AttendanceAdjustment adjustment = AttendanceAdjustment.builder()
                .attendance(attendance)
                .shift(shift)
                .teacher(teacher)
                .adjustmentType(request.getAdjustmentType())
                .requestedCheckIn(request.getRequestedCheckIn())
                .requestedCheckOut(request.getRequestedCheckOut())
                .reason(request.getReason())
                .proofImageUrl(request.getProofImageUrl())
                .approvalStatus(ApprovalStatus.PENDING)
                .build();

        AttendanceAdjustment saved = adjustmentRepository.save(adjustment);
        log.info("Teacher {} submitted attendance adjustment ID: {} for shift: {}", teacherId, saved.getId(), shift.getId());
        return mapToAdjustmentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceAdjustmentResponse> getMyAdjustments(Long teacherId) {
        return adjustmentRepository.findByTeacherIdOrderByCreatedAtDesc(teacherId).stream()
                .map(this::mapToAdjustmentResponse)
                .collect(Collectors.toList());
    }

    private Account findAccountOrThrow(Long userId) {
        return accountRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private double calculateHaversineDistance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6_371_000.0; // Earth radius in meters
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.asin(Math.sqrt(a));
    }

    private boolean checkIpInAllowedRanges(String clientIp, String allowedRanges) {
        if (clientIp == null || allowedRanges == null) {
            return false;
        }
        // Cho phep loopback / localhost khi test tren moi truong dev
        if ("127.0.0.1".equals(clientIp) || "0:0:0:0:0:0:0:1".equals(clientIp) || "::1".equals(clientIp) || "localhost".equalsIgnoreCase(clientIp)) {
            return true;
        }
        String[] ranges = allowedRanges.split(",");
        for (String r : ranges) {
            if (r.trim().equalsIgnoreCase(clientIp.trim()) || clientIp.trim().startsWith(r.trim().replace("/24", ""))) {
                return true;
            }
        }
        return false;
    }

    private TeachingShiftResponse mapToShiftResponse(TeachingShift s) {
        AttendanceRecordDetailResponse recordResp = attendanceRecordRepository.findByShiftId(s.getId())
                .map(this::mapToRecordDetailResponse)
                .orElse(null);
        return attendanceMapper.toShiftResponse(s, recordResp);
    }

    private AttendanceRecordDetailResponse mapToRecordDetailResponse(AttendanceRecord r) {
        return attendanceMapper.toRecordDetailResponse(r);
    }

    private AttendanceAdjustmentResponse mapToAdjustmentResponse(AttendanceAdjustment a) {
        return attendanceMapper.toAdjustmentResponse(a);
    }
}
