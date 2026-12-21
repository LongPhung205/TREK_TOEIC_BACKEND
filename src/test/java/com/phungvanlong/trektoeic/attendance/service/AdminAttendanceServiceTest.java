package com.phungvanlong.trektoeic.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceAdjustmentRepository;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.attendance.service.impl.AdminAttendanceServiceImpl;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AdminAttendanceServiceTest {

    @Mock
    private AttendanceRecordRepository attendanceRecordRepository;

    @Mock
    private AttendanceAdjustmentRepository adjustmentRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private AttendanceMapper attendanceMapper = org.mapstruct.factory.Mappers.getMapper(AttendanceMapper.class);

    @InjectMocks
    private AdminAttendanceServiceImpl service;

    private Account admin;
    private Account teacher;
    private CampusEntity campus;
    private TeachingShift shift;
    private AttendanceRecord record;
    private AttendanceAdjustment adjustment;

    @BeforeEach
    void setUp() {
        admin = Account.builder()
                .id(1L)
                .email("admin@trektoeic.com")
                .userProfile(UserProfile.builder().fullName("Admin Manager").build())
                .build();

        teacher = Account.builder()
                .id(102L)
                .email("teacher@trektoeic.com")
                .userProfile(UserProfile.builder().fullName("Hoang Yen").build())
                .build();

        campus = CampusEntity.builder()
                .id(2L)
                .code("BACH_KHOA")
                .name("Co so Bach Khoa")
                .build();

        shift = TeachingShift.builder()
                .id(10L)
                .shiftCode("SFT-BK-001")
                .campus(campus)
                .build();

        record = AttendanceRecord.builder()
                .id(100L)
                .teacher(teacher)
                .campus(campus)
                .shift(shift)
                .checkInTime(LocalDateTime.now().minusHours(2))
                .attendanceStatus(AttendanceRecordStatus.VALID)
                .build();

        adjustment = AttendanceAdjustment.builder()
                .id(50L)
                .teacher(teacher)
                .attendance(record)
                .shift(shift)
                .requestedCheckIn(LocalDateTime.now().minusHours(3))
                .requestedCheckOut(LocalDateTime.now().minusHours(1))
                .approvalStatus(ApprovalStatus.PENDING)
                .build();
    }

    @Test
    void testApproveAdjustment_Success() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(adjustmentRepository.findByIdWithLock(50L)).thenReturn(Optional.of(adjustment));
        when(adjustmentRepository.save(any(AttendanceAdjustment.class))).thenAnswer(inv -> inv.getArgument(0));

        AttendanceAdjustmentResponse response = service.approveAdjustment(50L, 1L);

        assertNotNull(response);
        assertEquals(ApprovalStatus.APPROVED, adjustment.getApprovalStatus());
        assertEquals(admin, adjustment.getReviewedBy());
        verify(attendanceRecordRepository).save(record);
    }

    @Test
    void testApproveAdjustment_WhenNotPending_ThrowsException() {
        adjustment.setApprovalStatus(ApprovalStatus.APPROVED);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(adjustmentRepository.findByIdWithLock(50L)).thenReturn(Optional.of(adjustment));

        AppException ex = assertThrows(AppException.class, () -> service.approveAdjustment(50L, 1L));
        assertEquals(ErrorCode.ATTENDANCE_ADJUSTMENT_ALREADY_REVIEWED, ex.getErrorCode());
        verify(attendanceRecordRepository, never()).save(any());
    }

    @Test
    void testRejectAdjustment_Success() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(adjustmentRepository.findByIdWithLock(50L)).thenReturn(Optional.of(adjustment));
        when(adjustmentRepository.save(any(AttendanceAdjustment.class))).thenAnswer(inv -> inv.getArgument(0));

        AttendanceAdjustmentResponse response = service.rejectAdjustment(50L, 1L, "Ly do khong hop le");

        assertNotNull(response);
        assertEquals(ApprovalStatus.REJECTED, adjustment.getApprovalStatus());
        assertEquals("Ly do khong hop le", adjustment.getAdminResponseNote());
        assertEquals(admin, adjustment.getReviewedBy());
    }

    @Test
    void testRejectAdjustment_WhenNotPending_ThrowsException() {
        adjustment.setApprovalStatus(ApprovalStatus.REJECTED);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(adjustmentRepository.findByIdWithLock(50L)).thenReturn(Optional.of(adjustment));

        AppException ex = assertThrows(AppException.class, () -> service.rejectAdjustment(50L, 1L, "Ly do khong hop le"));
        assertEquals(ErrorCode.ATTENDANCE_ADJUSTMENT_ALREADY_REVIEWED, ex.getErrorCode());
        verify(adjustmentRepository, never()).save(any());
    }

    @Test
    void testGetAttendanceRecords_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        when(attendanceRecordRepository.findAll(ArgumentMatchers.<Specification<AttendanceRecord>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(record)));

        Page<AttendanceRecordDetailResponse> result = service.getAttendanceRecords(
                campus.getId(), teacher.getId(), AttendanceRecordStatus.VALID, null, null, pageable
        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(100L, result.getContent().get(0).getId());
    }

    @Test
    void testExportAttendanceReportExcel_Success() {
        when(attendanceRecordRepository.findAll(ArgumentMatchers.<Specification<AttendanceRecord>>any(), any(Sort.class)))
                .thenReturn(List.of(record));

        byte[] excelBytes = service.exportAttendanceReportExcel(null, null, null, null, null);

        assertNotNull(excelBytes);
        assertTrue(excelBytes.length > 0);
    }
}
