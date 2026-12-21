package com.phungvanlong.trektoeic.timetable;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.timetable.mapper.TimetableMapper;
import com.phungvanlong.trektoeic.timetable.service.TimetableExcelExportService;
import com.phungvanlong.trektoeic.timetable.service.impl.TimetableServiceImpl;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Spy
    private TimetableExcelExportService excelExportService = new TimetableExcelExportService();

    @Spy
    private TimetableMapper timetableMapper = org.mapstruct.factory.Mappers.getMapper(TimetableMapper.class);

    @InjectMocks
    private TimetableServiceImpl timetableService;

    private Classroom room1;
    private Classroom room2;
    private CourseClass courseClass;
    private ScheduledSession session1;

    @BeforeEach
    void setUp() {
        room1 = Classroom.builder()
                .id(1L)
                .code("CG-P201")
                .campus("CAU_GIAY")
                .capacity(30)
                .roomType(RoomType.OFFLINE)
                .status(ClassroomStatus.AVAILABLE)
                .build();

        room2 = Classroom.builder()
                .id(2L)
                .code("BK-P301")
                .campus("BACH_KHOA")
                .capacity(25)
                .roomType(RoomType.HYBRID)
                .status(ClassroomStatus.AVAILABLE)
                .build();

        Course course = Course.builder()
                .id(10L)
                .courseCode("TOEIC650")
                .courseName("Khóa TOEIC 650+")
                .build();

        courseClass = CourseClass.builder()
                .id(100L)
                .classCode("TOEIC650-K01")
                .className("Lớp TOEIC 650 Khóa K01")
                .course(course)
                .currentStudents(20)
                .maxStudents(30)
                .build();

        UserProfile teacherProfile = UserProfile.builder()
                .fullName("Thầy Phùng Long")
                .build();

        Account teacher = Account.builder()
                .id(5L)
                .email("teacher@trektoeic.com")
                .userProfile(teacherProfile)
                .build();

        session1 = ScheduledSession.builder()
                .id(501L)
                .courseClass(courseClass)
                .sessionNumber(1)
                .sessionDate(LocalDate.of(2026, 11, 11)) // Wednesday
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .classroom(room1)
                .teacher(teacher)
                .isSubstitute(false)
                .sessionType(SessionType.REGULAR)
                .status(SessionStatus.SCHEDULED)
                .build();
    }

    @Test
    @DisplayName("Should assemble weekly timetable matrix grid accurately")
    void testGetWeeklyTimetable_Success() {
        LocalDate dateInWeek = LocalDate.of(2026, 11, 11); // Wednesday
        when(classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc())
                .thenReturn(List.of(room1, room2));
        when(scheduledSessionRepository.findWeeklySessionsWithDetails(any(), any(), eq(null)))
                .thenReturn(List.of(session1));

        TimetableGridResponse response = timetableService.getWeeklyTimetable(null, dateInWeek);

        assertThat(response).isNotNull();
        assertThat(response.getWeekStartDate()).isEqualTo(LocalDate.of(2026, 11, 9)); // Monday
        assertThat(response.getWeekEndDate()).isEqualTo(LocalDate.of(2026, 11, 15)); // Sunday
        assertThat(response.getWeekDates()).hasSize(7);
        assertThat(response.getRows()).hasSize(2);
        assertThat(response.getTotalSessionsInWeek()).isEqualTo(1);

        // Verify room1 has session on Wednesday (index 2: Mon=0, Tue=1, Wed=2)
        var room1Row = response.getRows().stream()
                .filter(r -> "CG-P201".equals(r.getClassroomCode()))
                .findFirst().orElseThrow();
        assertThat(room1Row.getTotalSessionsInWeek()).isEqualTo(1);
        assertThat(room1Row.getCells().get(2).getSessions()).hasSize(1);
        assertThat(room1Row.getCells().get(2).getSessions().get(0).getClassCode()).isEqualTo("TOEIC650-K01");
        assertThat(room1Row.getCells().get(2).getSessions().get(0).getTeacherName()).isEqualTo("Thầy Phùng Long");
    }

    @Test
    @DisplayName("Should export master weekly timetable to valid multi-sheet Excel file")
    void testExportWeeklyTimetableExcel_Success() throws IOException {
        LocalDate dateInWeek = LocalDate.of(2026, 11, 11);
        when(classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc())
                .thenReturn(List.of(room1, room2));
        when(scheduledSessionRepository.findWeeklySessionsWithDetails(any(), any(), eq(null)))
                .thenReturn(List.of(session1));

        byte[] excelBytes = timetableService.exportWeeklyTimetableExcel(null, dateInWeek);

        assertThat(excelBytes).isNotNull();
        assertThat(excelBytes.length).isGreaterThan(0);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excelBytes))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(2);
            assertThat(workbook.getSheetName(0)).isEqualTo("Thời Khóa Biểu Tuần");
            assertThat(workbook.getSheetName(1)).isEqualTo("Thống Kê Công Suất Phòng");
        }
    }
}
