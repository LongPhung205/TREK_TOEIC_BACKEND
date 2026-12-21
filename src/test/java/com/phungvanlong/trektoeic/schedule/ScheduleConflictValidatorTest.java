package com.phungvanlong.trektoeic.schedule;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;


@ExtendWith(MockitoExtension.class)
class ScheduleConflictValidatorTest {

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @InjectMocks
    private ScheduleConflictValidator conflictValidator;

    private Classroom classroom;

    @BeforeEach
    void setUp() {
        classroom = Classroom.builder()
                .id(1L)
                .code("CG-P201")
                .campus("CAU_GIAY")
                .roomType(RoomType.OFFLINE)
                .capacity(25)
                .status(ClassroomStatus.AVAILABLE)
                .build();
    }

    @Test
    @DisplayName("Ném ngoại lệ khi sức chứa phòng nhỏ hơn sĩ số tối đa của lớp")
    void testValidateRoomCapacityExceeded() {
        // Phòng 25 chỗ nhưng lớp đăng ký tối đa 30 học viên -> Báo lỗi ngay lập tức
        AppException exception = assertThrows(AppException.class, () ->
                conflictValidator.validateRoomCapacity(classroom, 30)
        );

        assertEquals(ErrorCode.SCHEDULE_CAPACITY_EXCEEDED, exception.getErrorCode());
        assertTrue(exception.getMessage().contains("nhỏ hơn sĩ số tối đa"));
    }

    @Test
    @DisplayName("Không ném lỗi khi sức chứa phòng đủ cho sĩ số lớp")
    void testValidateRoomCapacityValid() {
        assertDoesNotThrow(() -> conflictValidator.validateRoomCapacity(classroom, 25));
        assertDoesNotThrow(() -> conflictValidator.validateRoomCapacity(classroom, 20));
    }

    @Test
    @DisplayName("Chặn trùng phòng học khi đã có buổi học khác chiếm khung giờ đó")
    void testValidateRoomAvailabilityConflict() {
        CourseClass otherClass = CourseClass.builder().id(10L).classCode("TOEIC-K99").build();
        ScheduledSession existingSession = ScheduledSession.builder()
                .id(100L)
                .courseClass(otherClass)
                .sessionNumber(3)
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .build();

        when(scheduledSessionRepository.findConflictingSessionsForRoom(anyLong(), any(), any(), any(), isNull()))
                .thenReturn(List.of(existingSession));

        AppException ex = assertThrows(AppException.class, () ->
                conflictValidator.validateRoomAvailability(
                        1L,
                        LocalDate.of(2026, 3, 10),
                        LocalTime.of(18, 0),
                        LocalTime.of(20, 0),
                        null
                )
        );

        assertEquals(ErrorCode.SCHEDULE_ROOM_CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Phòng học đã bị trùng"));
        assertTrue(ex.getMessage().contains("TOEIC-K99"));
    }

    @Test
    @DisplayName("Cho phép xếp phòng nếu khung giờ phòng hoàn toàn rảnh")
    void testValidateRoomAvailabilityAvailable() {
        when(scheduledSessionRepository.findConflictingSessionsForRoom(anyLong(), any(), any(), any(), isNull()))
                .thenReturn(Collections.emptyList());

        assertDoesNotThrow(() ->
                conflictValidator.validateRoomAvailability(
                        1L,
                        LocalDate.of(2026, 3, 10),
                        LocalTime.of(18, 0),
                        LocalTime.of(20, 0),
                        null
                )
        );
    }

    @Test
    @DisplayName("Chặn xếp giảng viên khi giáo viên đã có ca dạy trùng giờ")
    void testValidateTeacherAvailabilityConflict() {
        CourseClass otherClass = CourseClass.builder().id(20L).classCode("TOEIC-K88").build();
        ScheduledSession existingSession = ScheduledSession.builder()
                .id(101L)
                .courseClass(otherClass)
                .sessionNumber(5)
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(21, 0))
                .build();

        when(scheduledSessionRepository.findConflictingSessionsForTeacher(anyLong(), any(), any(), any(), isNull()))
                .thenReturn(List.of(existingSession));

        AppException ex = assertThrows(AppException.class, () ->
                conflictValidator.validateTeacherAvailability(
                        5L,
                        LocalDate.of(2026, 3, 11),
                        LocalTime.of(19, 30),
                        LocalTime.of(21, 30),
                        null
                )
        );

        assertEquals(ErrorCode.SCHEDULE_TEACHER_CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Giảng viên đã có lịch giảng dạy"));
        assertTrue(ex.getMessage().contains("TOEIC-K88"));
    }
}
