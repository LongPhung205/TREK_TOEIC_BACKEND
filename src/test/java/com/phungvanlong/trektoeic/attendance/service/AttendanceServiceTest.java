package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceSessionRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceItemRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.StudentAttendanceItemRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AtRiskStudentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceSessionDataResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.attendance.service.impl.AttendanceServiceImpl;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private ClassAttendanceRepository classAttendanceRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Spy
    private AttendanceMapper attendanceMapper = new AttendanceMapper();

    @InjectMocks
    private AttendanceServiceImpl attendanceService;

    private CourseClass courseClass;
    private Account teacher;
    private Account student;
    private CourseEnrollment enrollment;

    @BeforeEach
    void setUp() {
        Course course = Course.builder().id(1L).courseName("TOEIC 650+").totalSessions(24).build();
        courseClass = CourseClass.builder().id(100L).classCode("TOEIC-K1").className("Lớp TOEIC K1").course(course).build();
        teacher = Account.builder().id(2L).email("teacher@trektoeic.com").build();
        student = Account.builder().id(50L).email("student@trektoeic.com").build();

        enrollment = CourseEnrollment.builder()
                .id(500L)
                .accountId(50L)
                .courseClass(courseClass)
                .studentName("Nguyen Van A")
                .studentEmail("student@trektoeic.com")
                .studentPhone("0987654321")
                .attendanceRate(100.0)
                .academicStatus(AcademicStatus.ACTIVE)
                .riskWarningLevel(RiskWarningLevel.NORMAL)
                .build();
    }

    @Test
    void recordAttendance_Success_CalculatesRate() {
        RecordAttendanceRequest request = RecordAttendanceRequest.builder()
                .sessionOrder(1)
                .attendanceDate(LocalDate.now())
                .records(List.of(
                        StudentAttendanceItemRequest.builder()
                                .studentId(50L)
                                .status(AttendanceStatus.PRESENT)
                                .notes("Đúng giờ")
                                .build()
                ))
                .build();

        ClassAttendance attendance = ClassAttendance.builder()
                .id(1L)
                .courseClass(courseClass)
                .student(student)
                .sessionOrder(1)
                .attendanceDate(LocalDate.now())
                .status(AttendanceStatus.PRESENT)
                .notes("Đúng giờ")
                .recordedBy(teacher)
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(accountRepository.findAllById(anyList())).thenReturn(List.of(student));
        when(classAttendanceRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        when(courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(100L))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of(attendance));

        List<AttendanceRecordResponse> responses = attendanceService.recordAttendance(100L, 2L, request);

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals(AttendanceStatus.PRESENT, responses.get(0).getStatus());

        // Verify enrollment rate updated to 100%
        verify(courseEnrollmentRepository).saveAll(anyList());
        assertEquals(100.0, enrollment.getAttendanceRate());
        assertEquals(RiskWarningLevel.NORMAL, enrollment.getRiskWarningLevel());
    }

    @Test
    void recordAttendance_TriggersAtRisk_WhenAbsences() {
        ClassAttendance att1 = ClassAttendance.builder()
                .courseClass(courseClass)
                .student(student)
                .sessionOrder(1)
                .status(AttendanceStatus.ABSENT_UNEXCUSED)
                .build();
        ClassAttendance att2 = ClassAttendance.builder()
                .courseClass(courseClass)
                .student(student)
                .sessionOrder(2)
                .status(AttendanceStatus.ABSENT_UNEXCUSED)
                .build();

        RecordAttendanceRequest request = RecordAttendanceRequest.builder()
                .sessionOrder(2)
                .attendanceDate(LocalDate.now())
                .records(List.of(
                        StudentAttendanceItemRequest.builder()
                                .studentId(50L)
                                .status(AttendanceStatus.ABSENT_UNEXCUSED)
                                .build()
                ))
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(accountRepository.findAllById(anyList())).thenReturn(List.of(student));
        when(classAttendanceRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        when(courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(100L))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of(att1, att2));

        attendanceService.recordAttendance(100L, 2L, request);

        // Consecutive absences >= 2 triggers At Risk!
        assertEquals(AcademicStatus.AT_RISK, enrollment.getAcademicStatus());
        assertEquals(RiskWarningLevel.WARNING_ATTENDANCE, enrollment.getRiskWarningLevel());
    }

    @Test
    void getClassRoster_Success() {
        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(100L)).thenReturn(List.of(enrollment));

        ClassRosterResponse roster = attendanceService.getClassRoster(100L);

        assertNotNull(roster);
        assertEquals(100L, roster.getClassId());
        assertEquals(1, roster.getTotalStudents());
        assertEquals(1, roster.getStudents().size());
        assertEquals("Nguyen Van A", roster.getStudents().get(0).getStudentName());
    }

    @Test
    void sendWarningAlert_Success() {
        SendWarningAlertRequest req = SendWarningAlertRequest.builder()
                .warningType("ATTENDANCE")
                .customMessage("Học viên chú ý tham gia buổi học bù.")
                .build();

        when(courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(100L, 50L))
                .thenReturn(Optional.of(enrollment));

        attendanceService.sendWarningAlert(100L, 50L, req);

        verify(courseEnrollmentRepository).save(enrollment);
        assertTrue(enrollment.getRiskNotes().contains("Học viên chú ý tham gia buổi học bù."));
    }

    @Test
    void getAttendanceSessionData_Success() {
        when(courseClassRepository.existsById(100L)).thenReturn(true);
        when(courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(100L, EnrollmentStatus.PAID))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndSessionOrderAndIsDeletedFalse(100L, 1))
                .thenReturn(List.of());

        AttendanceSessionDataResponse res = attendanceService.getAttendanceSessionData(100L, 1);

        assertNotNull(res);
        assertEquals(100L, res.getCourseClassId());
        assertEquals(1, res.getSessionNumber());
        assertEquals(1, res.getTotalStudents());
        assertEquals(1, res.getPresentCount());
        assertEquals(1, res.getAttendances().size());
        assertEquals("PRESENT", res.getAttendances().get(0).getStatus());
    }

    @Test
    void recordSessionAttendance_Success() {
        RecordAttendanceSessionRequest req = RecordAttendanceSessionRequest.builder()
                .sessionNumber(1)
                .attendances(List.of(
                        RecordAttendanceItemRequest.builder()
                                .studentId(50L)
                                .status("PRESENT")
                                .note("Đầy đủ")
                                .build()
                ))
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(accountRepository.findAllById(anyList())).thenReturn(List.of(student));
        when(scheduledSessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(100L))
                .thenReturn(List.of());

        when(courseClassRepository.existsById(100L)).thenReturn(true);
        when(courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(100L, EnrollmentStatus.PAID))
                .thenReturn(List.of(enrollment));
        when(courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(100L))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of());
        when(classAttendanceRepository.findByCourseClassIdAndSessionOrderAndIsDeletedFalse(100L, 1))
                .thenReturn(List.of());

        AttendanceSessionDataResponse res = attendanceService.recordSessionAttendance(100L, 2L, req);

        assertNotNull(res);
        assertEquals(1, res.getTotalStudents());
        verify(classAttendanceRepository).saveAll(anyList());
    }

    @Test
    void getAtRiskStudents_Success() {
        enrollment.setRiskWarningLevel(RiskWarningLevel.WARNING_ATTENDANCE);
        enrollment.setAttendanceRate(66.7);
        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(100L, EnrollmentStatus.PAID))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of());

        List<AtRiskStudentResponse> students = attendanceService.getAtRiskStudents(100L);

        assertNotNull(students);
        assertEquals(1, students.size());
        assertEquals("HIGH", students.get(0).getRiskLevel());
        assertEquals(50L, students.get(0).getStudentId());
    }

    @Test
    void getAtRiskStudents_ExcludesSafeStudents() {
        enrollment.setRiskWarningLevel(RiskWarningLevel.NORMAL);
        enrollment.setAttendanceRate(100.0);
        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(100L, EnrollmentStatus.PAID))
                .thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of());

        List<AtRiskStudentResponse> students = attendanceService.getAtRiskStudents(100L);

        assertNotNull(students);
        assertTrue(students.isEmpty());
    }

    @Test
    void getClassRoster_IncludesLeftEarlyInAttendedCount() {
        ClassAttendance leftEarlyAtt = ClassAttendance.builder()
                .id(99L)
                .courseClass(courseClass)
                .student(student)
                .sessionOrder(1)
                .status(AttendanceStatus.LEFT_EARLY)
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(100L)).thenReturn(List.of(enrollment));
        when(classAttendanceRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(100L))
                .thenReturn(List.of(leftEarlyAtt));

        ClassRosterResponse roster = attendanceService.getClassRoster(100L);

        assertNotNull(roster);
        assertEquals(1, roster.getStudents().size());
        assertEquals(1, roster.getStudents().get(0).getAttendedSessionsCount());
    }

    @Test
    void exportAttendanceCsv_Success() {
        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(100L, EnrollmentStatus.PAID))
                .thenReturn(List.of(enrollment));

        byte[] csv = attendanceService.exportAttendanceCsv(100L);

        assertNotNull(csv);
        assertTrue(csv.length > 0);
        String text = new String(csv, StandardCharsets.UTF_8);
        assertTrue(text.contains("Nguyen Van A"));
    }
}

