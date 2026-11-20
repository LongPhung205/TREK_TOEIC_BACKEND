package com.phungvanlong.trektoeic.attendance.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceAdjustmentRepository;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.attendance.service.AdminAttendanceService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.JoinType;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAttendanceServiceImpl implements AdminAttendanceService {

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceAdjustmentRepository adjustmentRepository;
    private final AccountRepository accountRepository;
    private final AttendanceMapper attendanceMapper;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String CHECK_IN_TIME = "checkInTime";

    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceRecordDetailResponse> getAttendanceRecords(
            Long campusId,
            Long teacherId,
            AttendanceRecordStatus status,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            Pageable pageable
    ) {
        Pageable effectivePageable = (pageable != null && pageable.getSort().isSorted())
                ? pageable
                : PageRequest.of(
                        pageable != null ? pageable.getPageNumber() : 0,
                        pageable != null ? pageable.getPageSize() : 20,
                        Sort.by(Sort.Direction.DESC, CHECK_IN_TIME)
                );

        Specification<AttendanceRecord> spec = buildFilterSpecification(campusId, teacherId, status, fromTime, toTime);
        Page<AttendanceRecord> records = attendanceRecordRepository.findAll(spec, effectivePageable);
        return records.map(this::mapToRecordDetailResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceAdjustmentResponse> getAdjustments(ApprovalStatus status, Pageable pageable) {
        Page<AttendanceAdjustment> adjustments;
        if (status != null) {
            adjustments = adjustmentRepository.findByApprovalStatusOrderByCreatedAtDesc(status, pageable);
        } else {
            adjustments = adjustmentRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        return adjustments.map(this::mapToAdjustmentResponse);
    }

    @Override
    @Transactional
    public AttendanceAdjustmentResponse approveAdjustment(Long adjustmentId, Long adminId) {
        Account admin = findAccountOrThrow(adminId);
        AttendanceAdjustment adjustment = adjustmentRepository.findByIdWithLock(adjustmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_ADJUSTMENT_NOT_FOUND));

        if (adjustment.getApprovalStatus() != ApprovalStatus.PENDING) {
            log.warn("Adjustment {} has already been reviewed: {}", adjustmentId, adjustment.getApprovalStatus());
            throw new AppException(ErrorCode.ATTENDANCE_ADJUSTMENT_ALREADY_REVIEWED);
        }

        adjustment.setApprovalStatus(ApprovalStatus.APPROVED);
        adjustment.setReviewedBy(admin);
        adjustment.setReviewedAt(LocalDateTime.now());

        // Update attendance record with requested times
        AttendanceRecord record = adjustment.getAttendance();
        if (adjustment.getRequestedCheckIn() != null) {
            record.setCheckInTime(adjustment.getRequestedCheckIn());
        }
        if (adjustment.getRequestedCheckOut() != null) {
            record.setCheckOutTime(adjustment.getRequestedCheckOut());
        }

        if (record.getCheckInTime() != null && record.getCheckOutTime() != null) {
            Duration duration = Duration.between(record.getCheckInTime(), record.getCheckOutTime());
            double hours = Math.max(0.0, duration.toMinutes() / 60.0);
            record.setActualTeachingHours(BigDecimal.valueOf(hours).setScale(2, RoundingMode.HALF_UP));
        }

        record.setAttendanceStatus(AttendanceRecordStatus.VALID);
        String note = (record.getNote() != null ? record.getNote() + " | " : "") +
                "[Đã duyệt bổ sung giờ công theo đơn giải trình #" + adjustment.getId() + "]";
        record.setNote(note);
        attendanceRecordRepository.save(record);

        AttendanceAdjustment saved = adjustmentRepository.save(adjustment);
        log.info("Admin {} approved adjustment ID: {} for teacher: {}", adminId, adjustmentId, adjustment.getTeacher().getId());
        return mapToAdjustmentResponse(saved);
    }

    @Override
    @Transactional
    public AttendanceAdjustmentResponse rejectAdjustment(Long adjustmentId, Long adminId, String note) {
        Account admin = findAccountOrThrow(adminId);
        AttendanceAdjustment adjustment = adjustmentRepository.findByIdWithLock(adjustmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_ADJUSTMENT_NOT_FOUND));

        if (adjustment.getApprovalStatus() != ApprovalStatus.PENDING) {
            log.warn("Adjustment {} has already been reviewed: {}", adjustmentId, adjustment.getApprovalStatus());
            throw new AppException(ErrorCode.ATTENDANCE_ADJUSTMENT_ALREADY_REVIEWED);
        }

        adjustment.setApprovalStatus(ApprovalStatus.REJECTED);
        adjustment.setAdminResponseNote(note);
        adjustment.setReviewedBy(admin);
        adjustment.setReviewedAt(LocalDateTime.now());

        AttendanceAdjustment saved = adjustmentRepository.save(adjustment);
        log.info("Admin {} rejected adjustment ID: {} for teacher: {}", adminId, adjustmentId, adjustment.getTeacher().getId());
        return mapToAdjustmentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportAttendanceReportExcel(
            Long campusId,
            Long teacherId,
            LocalDateTime fromTime,
            LocalDateTime toTime
    ) {
        Specification<AttendanceRecord> spec = buildFilterSpecification(campusId, teacherId, null, fromTime, toTime);
        List<AttendanceRecord> records = attendanceRecordRepository.findAll(spec, Sort.by(Sort.Direction.DESC, CHECK_IN_TIME));

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Báo cáo Chấm công");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            String[] columns = {
                    "STT", "Mã ca dạy", "Giảng viên", "Email", "Cơ sở",
                    "Check-in", "Khoảng cách GPS (m)", "IP Check-in",
                    "Check-out", "Tổng giờ dạy", "Trạng thái", "Ghi chú"
            };

            fillHeaderRow(sheet, headerStyle, columns);
            fillDataRows(sheet, records, dataStyle, columns.length);
            autoSizeColumns(sheet, columns.length);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Failed to generate Excel attendance report", e);
            throw new AppException(ErrorCode.EXPORT_FAILED);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        headerFont.setFontName("Times New Roman");

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        return headerStyle;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        Font dataFont = workbook.createFont();
        dataFont.setFontName("Times New Roman");
        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setFont(dataFont);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        return dataStyle;
    }

    private void fillHeaderRow(Sheet sheet, CellStyle headerStyle, String[] columns) {
        Row headerRow = sheet.createRow(0);
        headerRow.setHeightInPoints(24);
        for (int i = 0; i < columns.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void fillDataRows(Sheet sheet, List<AttendanceRecord> records, CellStyle dataStyle, int columnCount) {
        int rowIdx = 1;
        for (AttendanceRecord r : records) {
            Row row = sheet.createRow(rowIdx++);
            row.setHeightInPoints(20);

            String teacherName = (r.getTeacher().getUserProfile() != null && r.getTeacher().getUserProfile().getFullName() != null)
                    ? r.getTeacher().getUserProfile().getFullName()
                    : r.getTeacher().getEmail();

            row.createCell(0).setCellValue(rowIdx - 1);
            row.createCell(1).setCellValue(r.getShift().getShiftCode());
            row.createCell(2).setCellValue(teacherName);
            row.createCell(3).setCellValue(r.getTeacher().getEmail());
            row.createCell(4).setCellValue(r.getCampus().getName());
            row.createCell(5).setCellValue(r.getCheckInTime() != null ? r.getCheckInTime().format(DATE_TIME_FORMATTER) : "-");
            row.createCell(6).setCellValue(r.getCheckInDistanceMeters() != null ? r.getCheckInDistanceMeters() + "m" : "-");
            row.createCell(7).setCellValue(r.getCheckInIp() != null ? r.getCheckInIp() : "-");
            row.createCell(8).setCellValue(r.getCheckOutTime() != null ? r.getCheckOutTime().format(DATE_TIME_FORMATTER) : "-");
            row.createCell(9).setCellValue(r.getActualTeachingHours() != null ? r.getActualTeachingHours().doubleValue() : 0.0);
            row.createCell(10).setCellValue(r.getAttendanceStatus() != null ? r.getAttendanceStatus().name() : "-");
            row.createCell(11).setCellValue(r.getNote() != null ? r.getNote() : "");

            for (int c = 0; c < columnCount; c++) {
                row.getCell(c).setCellStyle(dataStyle);
            }
        }
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private Account findAccountOrThrow(Long userId) {
        return accountRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private AttendanceRecordDetailResponse mapToRecordDetailResponse(AttendanceRecord r) {
        return attendanceMapper.toRecordDetailResponse(r);
    }

    private AttendanceAdjustmentResponse mapToAdjustmentResponse(AttendanceAdjustment a) {
        return attendanceMapper.toAdjustmentResponse(a);
    }

    private Specification<AttendanceRecord> buildFilterSpecification(
            Long campusId,
            Long teacherId,
            AttendanceRecordStatus status,
            LocalDateTime fromTime,
            LocalDateTime toTime
    ) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("shift", JoinType.LEFT);
                Fetch<AttendanceRecord, Account> teacherFetch = root.fetch("teacher", JoinType.LEFT);
                teacherFetch.fetch("userProfile", JoinType.LEFT);
                root.fetch("campus", JoinType.LEFT);
                root.fetch("checkInCredential", JoinType.LEFT);
                root.fetch("checkOutCredential", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();
            if (campusId != null) {
                predicates.add(cb.equal(root.get("campus").get("id"), campusId));
            }
            if (teacherId != null) {
                predicates.add(cb.equal(root.get("teacher").get("id"), teacherId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("attendanceStatus"), status));
            }
            if (fromTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get(CHECK_IN_TIME), fromTime));
            }
            if (toTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get(CHECK_IN_TIME), toTime));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
