package com.phungvanlong.trektoeic.classroom.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.classroom.dto.request.ClassroomFilterRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomStatsResponse;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.mapper.ClassroomMapper;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomSpecification;
import com.phungvanlong.trektoeic.classroom.service.ClassroomService;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassroomServiceImpl implements ClassroomService {

    private final ClassroomRepository classroomRepository;
    private final ClassroomMapper classroomMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClassroomResponse> getClassrooms(ClassroomFilterRequest filter, Pageable pageable) {
        Specification<Classroom> spec = ClassroomSpecification.filter(filter);
        Page<Classroom> page = classroomRepository.findAll(spec, pageable);

        List<ClassroomResponse> content = page.getContent().stream()
                .map(classroomMapper::toResponse)
                .collect(Collectors.toList());

        return PageResponse.<ClassroomResponse>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassroomResponse> getAvailableClassrooms(Campus campus, RoomType roomType, Integer minCapacity) {
        ClassroomFilterRequest filter = ClassroomFilterRequest.builder()
                .campus(campus)
                .roomType(roomType)
                .status(ClassroomStatus.AVAILABLE)
                .minCapacity(minCapacity)
                .build();

        Specification<Classroom> spec = ClassroomSpecification.filter(filter);
        return classroomRepository.findAll(spec).stream()
                .map(classroomMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClassroomResponse getClassroomById(Long id) {
        Classroom classroom = classroomRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASSROOM_NOT_FOUND));

        return classroomMapper.toResponse(classroom);
    }

    @Override
    @Transactional
    public ClassroomResponse createClassroom(CreateClassroomRequest request) {
        String trimmedCode = request.getCode().trim().toUpperCase();
        if (classroomRepository.existsByCodeAndIsDeletedFalse(trimmedCode)) {
            throw new AppException(ErrorCode.CLASSROOM_CODE_EXISTED);
        }

        Classroom classroom = classroomMapper.toEntity(request);
        Classroom saved = classroomRepository.save(classroom);
        log.info("Tạo mới phòng học thành công: code={}, campus={}, capacity={}",
                saved.getCode(), saved.getCampus(), saved.getCapacity());

        return classroomMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ClassroomResponse updateClassroom(Long id, UpdateClassroomRequest request) {
        Classroom classroom = classroomRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASSROOM_NOT_FOUND));

        classroom.setCampus(request.getCampus());
        classroom.setRoomType(request.getRoomType());
        classroom.setCapacity(request.getCapacity());
        classroom.setStatus(request.getStatus());

        if (request.getEquipmentTags() != null) {
            try {
                classroom.setEquipmentTags(objectMapper.writeValueAsString(request.getEquipmentTags()));
            } catch (Exception e) {
                log.warn("Lỗi serialize equipmentTags: {}", e.getMessage());
            }
        }

        Classroom updated = classroomRepository.save(classroom);
        log.info("Cập nhật phòng học thành công: id={}, code={}", updated.getId(), updated.getCode());

        return classroomMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteClassroom(Long id) {
        Classroom classroom = classroomRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASSROOM_NOT_FOUND));

        classroom.setDeleted(true);
        classroomRepository.save(classroom);
        log.info("Đã xóa mềm phòng học: id={}, code={}", id, classroom.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public ClassroomStatsResponse getStats() {
        List<Classroom> allActive = classroomRepository.findAll().stream()
                .filter(c -> !c.isDeleted())
                .toList();

        long totalRooms = allActive.size();
        long availableRooms = allActive.stream().filter(c -> c.getStatus() == ClassroomStatus.AVAILABLE).count();
        long maintenanceRooms = allActive.stream().filter(c -> c.getStatus() == ClassroomStatus.MAINTENANCE).count();
        long totalCapacity = allActive.stream().mapToLong(c -> c.getCapacity() != null ? c.getCapacity() : 0).sum();

        return ClassroomStatsResponse.builder()
                .totalRooms(totalRooms)
                .availableRooms(availableRooms)
                .maintenanceRooms(maintenanceRooms)
                .totalCapacity(totalCapacity)
                .build();
    }
}
