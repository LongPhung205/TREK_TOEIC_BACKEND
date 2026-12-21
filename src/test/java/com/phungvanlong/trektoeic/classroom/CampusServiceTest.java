package com.phungvanlong.trektoeic.classroom;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.classroom.service.impl.CampusServiceImpl;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.classroom.mapper.CampusMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class CampusServiceTest {

    @Mock
    private CampusRepository campusRepository;

    @Mock
    private ClassroomRepository classroomRepository;

    @Spy
    private CampusMapper campusMapper = org.mapstruct.factory.Mappers.getMapper(CampusMapper.class);

    @InjectMocks
    private CampusServiceImpl campusService;

    private CampusEntity cauGiay;
    private CampusEntity bachKhoa;

    @BeforeEach
    void setUp() {
        cauGiay = CampusEntity.builder()
                .id(1L)
                .code("CAU_GIAY")
                .name("Cơ sở Cầu Giấy")
                .address("Số 26, Dịch Vọng Hậu, Cầu Giấy")
                .phone("0912345678")
                .status("ACTIVE")
                .build();

        bachKhoa = CampusEntity.builder()
                .id(2L)
                .code("BACH_KHOA")
                .name("Cơ sở Bách Khoa")
                .address("Số 1, Đại Cồ Việt, Hai Bà Trưng")
                .phone("0987654321")
                .status("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("Lấy danh sách tất cả cơ sở kèm số lượng phòng học")
    void testGetAllCampuses() {
        when(campusRepository.findByIsDeletedFalseOrderByNameAsc()).thenReturn(List.of(cauGiay, bachKhoa));
        when(classroomRepository.countByCampusAndIsDeletedFalse("CAU_GIAY")).thenReturn(5L);
        when(classroomRepository.countByCampusAndIsDeletedFalse("BACH_KHOA")).thenReturn(3L);

        List<CampusResponse> results = campusService.getAllCampuses(null, null);

        assertNotNull(results);
        assertEquals(2, results.size());
        assertEquals("CAU_GIAY", results.get(0).getCode());
        assertEquals(5L, results.get(0).getClassroomCount());
        assertEquals("BACH_KHOA", results.get(1).getCode());
        assertEquals(3L, results.get(1).getClassroomCount());
    }

    @Test
    @DisplayName("Lấy chi tiết cơ sở thành công")
    void testGetCampusByIdSuccess() {
        when(campusRepository.findById(1L)).thenReturn(Optional.of(cauGiay));
        when(classroomRepository.countByCampusAndIsDeletedFalse("CAU_GIAY")).thenReturn(5L);

        CampusResponse response = campusService.getCampusById(1L);

        assertNotNull(response);
        assertEquals("CAU_GIAY", response.getCode());
        assertEquals("Cơ sở Cầu Giấy", response.getName());
    }

    @Test
    @DisplayName("Ném ngoại lệ CAMPUS_NOT_FOUND khi ID không tồn tại")
    void testGetCampusByIdNotFound() {
        when(campusRepository.findById(99L)).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> campusService.getCampusById(99L));
        assertEquals(ErrorCode.CAMPUS_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("Tạo mới cơ sở thành công")
    void testCreateCampusSuccess() {
        CreateCampusRequest request = CreateCampusRequest.builder()
                .code("MY_DINH")
                .name("Cơ sở Mỹ Đình")
                .address("Số 8 Lê Đức Thọ, Nam Từ Liêm")
                .phone("0933221100")
                .status("ACTIVE")
                .build();

        when(campusRepository.existsByCodeAndIsDeletedFalse("MY_DINH")).thenReturn(false);
        when(campusRepository.save(any(CampusEntity.class))).thenAnswer(invocation -> {
            CampusEntity c = invocation.getArgument(0);
            c.setId(3L);
            return c;
        });
        when(classroomRepository.countByCampusAndIsDeletedFalse("MY_DINH")).thenReturn(0L);

        CampusResponse response = campusService.createCampus(request);

        assertNotNull(response);
        assertEquals("MY_DINH", response.getCode());
        assertEquals("Cơ sở Mỹ Đình", response.getName());
        assertEquals(0L, response.getClassroomCount());
        verify(campusRepository).save(any(CampusEntity.class));
    }

    @Test
    @DisplayName("Ném ngoại lệ CAMPUS_CODE_EXISTED khi mã cơ sở bị trùng")
    void testCreateCampusDuplicateCodeThrowsException() {
        CreateCampusRequest request = CreateCampusRequest.builder()
                .code("CAU_GIAY")
                .name("Cơ sở Cầu Giấy Trùng")
                .build();

        when(campusRepository.existsByCodeAndIsDeletedFalse("CAU_GIAY")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> campusService.createCampus(request));
        assertEquals(ErrorCode.CAMPUS_CODE_EXISTED, ex.getErrorCode());
        verify(campusRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cập nhật thông tin cơ sở thành công")
    void testUpdateCampusSuccess() {
        UpdateCampusRequest request = UpdateCampusRequest.builder()
                .name("Cơ sở Cầu Giấy - Đã Đổi Tên")
                .address("Số 28, Dịch Vọng Hậu")
                .phone("0912999888")
                .status("ACTIVE")
                .build();

        when(campusRepository.findById(1L)).thenReturn(Optional.of(cauGiay));
        when(campusRepository.save(any(CampusEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(classroomRepository.countByCampusAndIsDeletedFalse("CAU_GIAY")).thenReturn(5L);

        CampusResponse response = campusService.updateCampus(1L, request);

        assertNotNull(response);
        assertEquals("Cơ sở Cầu Giấy - Đã Đổi Tên", response.getName());
        assertEquals("0912999888", response.getPhone());
        verify(campusRepository).save(cauGiay);
    }

    @Test
    @DisplayName("Xóa cơ sở thành công khi không có phòng học")
    void testDeleteCampusSuccess() {
        when(campusRepository.findById(1L)).thenReturn(Optional.of(cauGiay));
        when(classroomRepository.countByCampusAndIsDeletedFalse("CAU_GIAY")).thenReturn(0L);

        campusService.deleteCampus(1L);

        assertTrue(cauGiay.isDeleted());
        verify(campusRepository).save(cauGiay);
    }

    @Test
    @DisplayName("Chặn xóa cơ sở khi đang có phòng học trực thuộc")
    void testDeleteCampusHasClassroomsThrowsException() {
        when(campusRepository.findById(1L)).thenReturn(Optional.of(cauGiay));
        when(classroomRepository.countByCampusAndIsDeletedFalse("CAU_GIAY")).thenReturn(3L);

        AppException ex = assertThrows(AppException.class, () -> campusService.deleteCampus(1L));
        assertEquals(ErrorCode.CAMPUS_HAS_CLASSROOMS, ex.getErrorCode());
        assertFalse(cauGiay.isDeleted());
        verify(campusRepository, never()).save(any());
    }
}

