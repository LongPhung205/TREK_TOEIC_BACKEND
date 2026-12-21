package com.phungvanlong.trektoeic.classroom;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomStatsResponse;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.mapper.ClassroomMapper;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.classroom.service.impl.ClassroomServiceImpl;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class ClassroomServiceTest {

    @Mock
    private ClassroomRepository classroomRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Spy
    private ClassroomMapper classroomMapper = org.mapstruct.factory.Mappers.getMapper(ClassroomMapper.class);

    @InjectMocks
    private ClassroomServiceImpl classroomService;

    private Classroom existingRoom;

    @BeforeEach
    void setUp() {
        existingRoom = Classroom.builder()
                .id(1L)
                .code("CG-P201")
                .campus("CAU_GIAY")
                .roomType(RoomType.OFFLINE)
                .capacity(35)
                .equipmentTags("[\"PROJECTOR\", \"SOUND_SYSTEM\"]")
                .status(ClassroomStatus.AVAILABLE)
                .build();
    }

    @Test
    @DisplayName("Tạo mới phòng học thành công")
    void testCreateClassroomSuccess() {
        CreateClassroomRequest request = CreateClassroomRequest.builder()
                .code("CG-P202")
                .campus("CAU_GIAY")
                .roomType(RoomType.HYBRID)
                .capacity(30)
                .equipmentTags(List.of("CAMERA_360", "PROJECTOR"))
                .build();

        when(classroomRepository.existsByCodeAndIsDeletedFalse("CG-P202")).thenReturn(false);
        when(classroomRepository.save(any(Classroom.class))).thenAnswer(invocation -> {
            Classroom c = invocation.getArgument(0);
            c.setId(2L);
            return c;
        });

        ClassroomResponse response = classroomService.createClassroom(request);

        assertNotNull(response);
        assertEquals("CG-P202", response.getCode());
        assertEquals("CAU_GIAY", response.getCampus());
        assertEquals(RoomType.HYBRID, response.getRoomType());
        assertEquals(30, response.getCapacity());
        assertEquals(ClassroomStatus.AVAILABLE, response.getStatus());
        verify(classroomRepository).save(any(Classroom.class));
    }

    @Test
    @DisplayName("Ném ngoại lệ CLASSROOM_CODE_EXISTED khi trùng mã phòng")
    void testCreateClassroomDuplicateCodeThrowsException() {
        CreateClassroomRequest request = CreateClassroomRequest.builder()
                .code("CG-P201")
                .campus("CAU_GIAY")
                .roomType(RoomType.OFFLINE)
                .capacity(35)
                .build();

        when(classroomRepository.existsByCodeAndIsDeletedFalse("CG-P201")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> classroomService.createClassroom(request));
        assertEquals(ErrorCode.CLASSROOM_CODE_EXISTED, ex.getErrorCode());
        verify(classroomRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cập nhật phòng học thành công")
    void testUpdateClassroomSuccess() {
        UpdateClassroomRequest request = UpdateClassroomRequest.builder()
                .campus("BACH_KHOA")
                .roomType(RoomType.OFFLINE)
                .capacity(40)
                .equipmentTags(List.of("PROJECTOR", "SOUND_SYSTEM", "AIR_CONDITIONER"))
                .status(ClassroomStatus.MAINTENANCE)
                .build();

        when(classroomRepository.findById(1L)).thenReturn(Optional.of(existingRoom));
        when(classroomRepository.save(any(Classroom.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClassroomResponse response = classroomService.updateClassroom(1L, request);

        assertNotNull(response);
        assertEquals("BACH_KHOA", response.getCampus());
        assertEquals(40, response.getCapacity());
        assertEquals(ClassroomStatus.MAINTENANCE, response.getStatus());
        verify(classroomRepository).save(existingRoom);
    }

    @Test
    @DisplayName("Xóa mềm phòng học thành công")
    void testDeleteClassroomSuccess() {
        when(classroomRepository.findById(1L)).thenReturn(Optional.of(existingRoom));

        classroomService.deleteClassroom(1L);

        assertTrue(existingRoom.isDeleted());
        verify(classroomRepository).save(existingRoom);
    }

    @Test
    @DisplayName("Tính toán thống kê chính xác 4 thẻ KPI")
    void testGetStats() {
        Classroom room1 = Classroom.builder().id(1L).capacity(30).status(ClassroomStatus.AVAILABLE).build();
        Classroom room2 = Classroom.builder().id(2L).capacity(40).status(ClassroomStatus.AVAILABLE).build();
        Classroom room3 = Classroom.builder().id(3L).capacity(20).status(ClassroomStatus.MAINTENANCE).build();

        when(classroomRepository.findAll()).thenReturn(Arrays.asList(room1, room2, room3));

        ClassroomStatsResponse stats = classroomService.getStats();

        assertNotNull(stats);
        assertEquals(3, stats.getTotalRooms());
        assertEquals(2, stats.getAvailableRooms());
        assertEquals(1, stats.getMaintenanceRooms());
        assertEquals(90, stats.getTotalCapacity());
    }
}
