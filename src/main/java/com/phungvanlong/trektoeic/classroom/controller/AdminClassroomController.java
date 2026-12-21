package com.phungvanlong.trektoeic.classroom.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.classroom.dto.request.ClassroomFilterRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomStatsResponse;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.service.ClassroomService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/classrooms", "/admin/classrooms"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
@Tag(name = "Admin Classroom Management", description = "Các API Quản trị Cơ sở vật chất & Phòng học (LH03)")
public class AdminClassroomController {

    private final ClassroomService classroomService;

    @GetMapping
    @Operation(summary = "Lấy danh sách phòng học có phân trang và bộ lọc")
    public ResponseEntity<ApiResponse<PageResponse<ClassroomResponse>>> getClassrooms(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) ClassroomStatus status,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "code") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("DESC") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        ClassroomFilterRequest filter = ClassroomFilterRequest.builder()
                .keyword(keyword)
                .campus(campus)
                .roomType(roomType)
                .status(status)
                .minCapacity(minCapacity)
                .build();

        PageResponse<ClassroomResponse> response = classroomService.getClassrooms(filter, pageable);
        return ResponseEntity.ok(ApiResponse.<PageResponse<ClassroomResponse>>builder()
                .code(1000)
                .message("Lấy danh sách phòng học thành công")
                .data(response)
                .build());
    }

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê phòng học cho 4 thẻ KPI")
    public ResponseEntity<ApiResponse<ClassroomStatsResponse>> getStats() {
        ClassroomStatsResponse stats = classroomService.getStats();
        return ResponseEntity.ok(ApiResponse.<ClassroomStatsResponse>builder()
                .code(1000)
                .message("Lấy thống kê phòng học thành công")
                .data(stats)
                .build());
    }

    @GetMapping("/available")
    @Operation(summary = "Lấy danh sách phòng khả dụng theo cơ sở và sức chứa để chọn trong modal tạo lớp")
    public ResponseEntity<ApiResponse<List<ClassroomResponse>>> getAvailableClassrooms(
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) Integer minCapacity
    ) {
        List<ClassroomResponse> available = classroomService.getAvailableClassrooms(campus, roomType, minCapacity);
        return ResponseEntity.ok(ApiResponse.<List<ClassroomResponse>>builder()
                .code(1000)
                .message("Lấy danh sách phòng khả dụng thành công")
                .data(available)
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết phòng học theo ID")
    public ResponseEntity<ApiResponse<ClassroomResponse>> getClassroomById(@PathVariable Long id) {
        ClassroomResponse response = classroomService.getClassroomById(id);
        return ResponseEntity.ok(ApiResponse.<ClassroomResponse>builder()
                .code(1000)
                .message("Lấy thông tin phòng học thành công")
                .data(response)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo mới phòng học")
    public ResponseEntity<ApiResponse<ClassroomResponse>> createClassroom(@Valid @RequestBody CreateClassroomRequest request) {
        ClassroomResponse response = classroomService.createClassroom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassroomResponse>builder()
                .code(1000)
                .message("Tạo phòng học thành công")
                .data(response)
                .build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin phòng học")
    public ResponseEntity<ApiResponse<ClassroomResponse>> updateClassroom(
            @PathVariable Long id,
            @Valid @RequestBody UpdateClassroomRequest request
    ) {
        ClassroomResponse response = classroomService.updateClassroom(id, request);
        return ResponseEntity.ok(ApiResponse.<ClassroomResponse>builder()
                .code(1000)
                .message("Cập nhật phòng học thành công")
                .data(response)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mềm phòng học")
    public ResponseEntity<ApiResponse<Void>> deleteClassroom(@PathVariable Long id) {
        classroomService.deleteClassroom(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(1000)
                .message("Xóa phòng học thành công")
                .build());
    }
}
