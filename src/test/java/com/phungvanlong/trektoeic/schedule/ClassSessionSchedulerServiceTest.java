package com.phungvanlong.trektoeic.schedule;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassKpiStatsResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.PreviewScheduleResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.service.VietnamHolidayService;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.PreviewScheduleRequest;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.repository.ClassScheduleRepository;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import com.phungvanlong.trektoeic.schedule.service.impl.ClassSessionSchedulerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class ClassSessionSchedulerServiceTest {

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private ClassScheduleRepository classScheduleRepository;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private VietnamHolidayService holidayService = new VietnamHolidayService();

    @Mock
    private ScheduleConflictValidator conflictValidator;

    @Spy
    private ScheduleMapper scheduleMapper = org.mapstruct.factory.Mappers.getMapper(ScheduleMapper.class);

    @InjectMocks
    private ClassSessionSchedulerServiceImpl schedulerService;

    private Course course;
    private CourseClass courseClass;
    private Classroom classroom;
    private Account teacher;
    private List<ClassSchedule> schedules;

    @BeforeEach
    void setUp() {
        course = Course.builder()
                .id(1L)
                .courseCode("TOEIC_650")
                .courseName("TOEIC 650+")
                .totalSessions(24)
                .build();

        teacher = Account.builder()
                .id(10L)
                .email("teacher@trektoeic.edu.vn")
                .phoneNumber("0912345678")
                .build();

        classroom = Classroom.builder()
                .id(100L)
                .code("CG-P201")
                .campus("CAU_GIAY")
                .roomType(RoomType.OFFLINE)
                .capacity(35)
                .status(ClassroomStatus.AVAILABLE)
                .build();

        courseClass = CourseClass.builder()
                .id(200L)
                .course(course)
                .teacher(teacher)
                .classCode("TOEIC650-K01")
                .className("Lớp TOEIC 650 K01")
                .learningFormat(LearningFormat.OFFLINE)
                .startDate(LocalDate.of(2026, 2, 9)) // Thứ Hai 09/02/2026 (trước Tết Bính Ngọ 1 tuần)
                .endDate(LocalDate.of(2026, 5, 30))
                .maxStudents(25)
                .currentStudents(0)
                .status(ClassStatus.OPEN)
                .build();

        // Lịch Thứ 2, Thứ 4, Thứ 6 (ca 18:00 - 20:00)
        ClassSchedule mon = ClassSchedule.builder()
                .courseClass(courseClass)
                .dayOfWeek(2) // Thứ Hai
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .defaultClassroom(classroom)
                .build();

        ClassSchedule wed = ClassSchedule.builder()
                .courseClass(courseClass)
                .dayOfWeek(4) // Thứ Tư
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .defaultClassroom(classroom)
                .build();

        ClassSchedule fri = ClassSchedule.builder()
                .courseClass(courseClass)
                .dayOfWeek(6) // Thứ Sáu
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .defaultClassroom(classroom)
                .build();

        schedules = Arrays.asList(mon, wed, fri);
    }

    @Test
    @DisplayName("Sinh chính xác số buổi học và tự động bỏ qua tuần nghỉ Tết Nguyên Đán 2026")
    void testGenerateSessionsSkippingTetHolidays() {
        int totalSessions = 24;
        List<ScheduledSession> generatedSessions = schedulerService.generatePreviewSessions(courseClass, schedules, totalSessions);

        assertNotNull(generatedSessions);
        assertEquals(24, generatedSessions.size(), "Số lượng buổi học phải khớp chính xác với totalSessions của khóa học");

        // Buổi 1: Thứ Hai 09/02/2026
        assertEquals(1, generatedSessions.get(0).getSessionNumber());
        assertEquals(LocalDate.of(2026, 2, 9), generatedSessions.get(0).getSessionDate());

        // Buổi 2: Thứ Tư 11/02/2026
        assertEquals(LocalDate.of(2026, 2, 11), generatedSessions.get(1).getSessionDate());

        // Buổi 3: Thứ Sáu 13/02/2026
        assertEquals(LocalDate.of(2026, 2, 13), generatedSessions.get(2).getSessionDate());

        // Tuần kế tiếp từ 16/02/2026 đến 22/02/2026 là TUẦN NGHỈ TẾT BÍNH NGỌ!
        // Không buổi học nào được phép rơi vào các ngày từ 16/02 đến 21/02/2026
        for (ScheduledSession session : generatedSessions) {
            LocalDate date = session.getSessionDate();
            boolean isTetHoliday = date.isAfter(LocalDate.of(2026, 2, 15)) && date.isBefore(LocalDate.of(2026, 2, 22));
            assertFalse(isTetHoliday, "Buổi học không được trùng vào ngày nghỉ Tết Nguyên Đán: " + date);
        }

        // Ngày 21/02/2026 (Mùng 5 Tết) rơi vào Thứ Bảy -> Thứ Hai 23/02/2026 là ngày Nghỉ bù!
        // Do đó, Buổi 4 phải được xếp vào Thứ Tư kế tiếp (25/02/2026)
        assertEquals(4, generatedSessions.get(3).getSessionNumber());
        assertEquals(LocalDate.of(2026, 2, 25), generatedSessions.get(3).getSessionDate());

        // Buổi cuối cùng (24)
        ScheduledSession lastSession = generatedSessions.get(23);
        assertEquals(24, lastSession.getSessionNumber());
        assertNotNull(lastSession.getSessionDate());
        assertTrue(lastSession.getSessionDate().isAfter(LocalDate.of(2026, 4, 1)));
    }

    @Test
    @DisplayName("Persist lịch học thành công, cập nhật ngày kết thúc của lớp học chính xác")
    void testGenerateAndPersistSessions() {
        when(courseClassRepository.findByIdAndIsDeletedFalse(200L)).thenReturn(Optional.of(courseClass));
        when(scheduledSessionRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<ScheduledSession> result = schedulerService.generateAndPersistSessions(200L, schedules);

        assertEquals(24, result.size());
        verify(classScheduleRepository).deleteByCourseClassId(200L);
        verify(scheduledSessionRepository).deleteByCourseClassId(200L);
        verify(classScheduleRepository).saveAll(schedules);
        verify(courseClassRepository).save(courseClass);

        // Ngày kết thúc của lớp học phải bằng ngày của buổi học cuối cùng
        LocalDate expectedEndDate = result.get(23).getSessionDate();
        assertEquals(expectedEndDate, courseClass.getEndDate());
    }

    @Test
    @DisplayName("Xem trước lịch học tự động né ngày lễ trước khi mở lớp")
    void testPreviewSchedule() {
        when(courseRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(course));

        PreviewScheduleRequest req =
                PreviewScheduleRequest.builder()
                        .courseId(1L)
                        .startDate(LocalDate.of(2026, 2, 9))
                        .schedules(List.of(
                                ClassScheduleItemRequest.builder()
                                        .dayOfWeek(2).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).build(),
                                ClassScheduleItemRequest.builder()
                                        .dayOfWeek(4).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).build(),
                                ClassScheduleItemRequest.builder()
                                        .dayOfWeek(6).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).build()
                        ))
                        .build();

        PreviewScheduleResponse preview = schedulerService.previewSchedule(req);

        assertNotNull(preview);
        assertEquals(24, preview.getTotalSessions());
        assertEquals(24, preview.getSessions().size());
        assertNotNull(preview.getCalculatedEndDate());
    }

    @Test
    @DisplayName("Tính toán 4 thẻ KPI tuyển sinh và lớp học chính xác")
    void testGetClassKpiStats() {
        when(courseClassRepository.countByIsDeletedFalse()).thenReturn(10L);
        when(courseClassRepository.countByStatusAndIsDeletedFalse(ClassStatus.OPEN)).thenReturn(6L);
        when(courseClassRepository.countByStatusAndIsDeletedFalse(ClassStatus.IN_PROGRESS)).thenReturn(3L);

        CourseClass c1 = CourseClass.builder().id(1L).currentStudents(20).build();
        CourseClass c2 = CourseClass.builder().id(2L).currentStudents(25).build();
        when(courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc()).thenReturn(List.of(c1, c2));

        ClassKpiStatsResponse stats = schedulerService.getClassKpiStats();

        assertNotNull(stats);
        assertEquals(10L, stats.getTotalClasses());
        assertEquals(6L, stats.getOpenClasses());
        assertEquals(3L, stats.getInProgressClasses());
        assertEquals(45L, stats.getTotalStudents());
    }

    @Test
    @DisplayName("Tự động tính toán ngày bế giảng né ngày lễ khi tạo lớp không truyền endDate")
    void testCreateClassWithScheduleCalculatesEndDateAutomatically() {
        when(courseClassRepository.existsByClassCodeAndIsDeletedFalse("TOEIC650-NEW")).thenReturn(false);
        when(courseRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(course));
        when(accountRepository.findById(10L)).thenReturn(Optional.of(teacher));
        when(classroomRepository.findById(100L)).thenReturn(Optional.of(classroom));
        when(courseClassRepository.save(any(CourseClass.class))).thenAnswer(inv -> {
            CourseClass c = inv.getArgument(0);
            c.setId(999L);
            return c;
        });
        when(courseClassRepository.findByIdAndIsDeletedFalse(999L)).thenAnswer(inv -> {
            return Optional.of(CourseClass.builder()
                    .id(999L)
                    .course(course)
                    .teacher(teacher)
                    .classCode("TOEIC650-NEW")
                    .className("TOEIC 650 New")
                    .learningFormat(LearningFormat.OFFLINE)
                    .startDate(LocalDate.of(2026, 2, 9))
                    .endDate(LocalDate.of(2026, 4, 15))
                    .maxStudents(25)
                    .currentStudents(0)
                    .status(ClassStatus.OPEN)
                    .build());
        });
        when(classScheduleRepository.findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(999L)).thenReturn(schedules);

        CreateClassRequest req = CreateClassRequest.builder()
                .courseId(1L)
                .classCode("TOEIC650-NEW")
                .className("TOEIC 650 New")
                .learningFormat(LearningFormat.OFFLINE)
                .startDate(LocalDate.of(2026, 2, 9))
                .endDate(null)
                .maxStudents(25)
                .teacherId(10L)
                .schedules(List.of(
                        ClassScheduleItemRequest.builder()
                                .dayOfWeek(2).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).defaultClassroomId(100L).build(),
                        ClassScheduleItemRequest.builder()
                                .dayOfWeek(4).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).defaultClassroomId(100L).build(),
                        ClassScheduleItemRequest.builder()
                                .dayOfWeek(6).startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(20, 0)).defaultClassroomId(100L).build()
                ))
                .build();

        var summary = schedulerService.createClassWithSchedule(req);

        assertNotNull(summary);
        verify(scheduledSessionRepository).saveAll(any());
        verify(courseClassRepository, atLeastOnce()).save(any(CourseClass.class));
    }

    @Test
    @DisplayName("Tự động chuyển trạng thái lớp sang IN_PROGRESS khi đến ngày khai giảng")
    void testAutoTransitionStartedClasses() {
        when(courseClassRepository.autoTransitionClassesToStatus(any(LocalDate.class), any(), eq(ClassStatus.IN_PROGRESS)))
                .thenReturn(3);

        int transitioned = schedulerService.autoTransitionStartedClasses();

        assertEquals(3, transitioned);
        ArgumentCaptor<List<ClassStatus>> statuses = ArgumentCaptor.forClass(List.class);
        verify(courseClassRepository).autoTransitionClassesToStatus(any(LocalDate.class), statuses.capture(), eq(ClassStatus.IN_PROGRESS));
        assertTrue(statuses.getValue().contains(ClassStatus.REGISTRATION_CLOSED));
    }

    @Test
    @DisplayName("parseScheduleTextToItems: Trích xuất lịch 2-4-6 và khung giờ chính xác từ chuỗi văn bản")
    void testParseScheduleTextToItems() {
        var items = schedulerService.parseScheduleTextToItems("T2-4-6 (19:30 - 21:00)", 100L);
        assertEquals(3, items.size());
        assertEquals(2, items.get(0).getDayOfWeek());
        assertEquals(LocalTime.of(19, 30), items.get(0).getStartTime());
        assertEquals(LocalTime.of(21, 0), items.get(0).getEndTime());
        assertEquals(100L, items.get(0).getDefaultClassroomId());

        assertEquals(4, items.get(1).getDayOfWeek());
        assertEquals(6, items.get(2).getDayOfWeek());
    }

    @Test
    @DisplayName("resolveDefaultClassroomId: Trả về phòng học khớp mã phòng hoặc phòng khả dụng đầu tiên")
    void testResolveDefaultClassroomId() {
        when(classroomRepository.findByCodeAndIsDeletedFalse("CG-P201")).thenReturn(Optional.of(classroom));

        Long roomId = schedulerService.resolveDefaultClassroomId("CG-P201");
        assertEquals(100L, roomId);
    }
}
