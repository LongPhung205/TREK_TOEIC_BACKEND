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
import com.phungvanlong.trektoeic.classroom.dto.request.CreateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusGeofenceRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.PublicIpResponse;
import com.phungvanlong.trektoeic.classroom.service.CampusService;
import com.phungvanlong.trektoeic.classroom.service.PublicIpService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/campuses", "/admin/campuses"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
@Tag(name = "Admin Campus Management", description = "Các API Quản trị Cơ sở Đào tạo (Campuses)")
public class AdminCampusController {

    private final CampusService campusService;
    private final PublicIpService publicIpService;
    private final FileStorageService fileStorageService;

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả cơ sở đào tạo")
    public ResponseEntity<ApiResponse<List<CampusResponse>>> getAllCampuses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        List<CampusResponse> campuses = campusService.getAllCampuses(keyword, status);
        return ResponseEntity.ok(ApiResponse.<List<CampusResponse>>builder()
                .code(1000)
                .message("Lấy danh sách cơ sở thành công")
                .data(campuses)
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết cơ sở đào tạo theo ID")
    public ResponseEntity<ApiResponse<CampusResponse>> getCampusById(@PathVariable Long id) {
        CampusResponse campus = campusService.getCampusById(id);
        return ResponseEntity.ok(ApiResponse.<CampusResponse>builder()
                .code(1000)
                .message("Lấy thông tin cơ sở thành công")
                .data(campus)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo mới cơ sở đào tạo")
    public ResponseEntity<ApiResponse<CampusResponse>> createCampus(@Valid @RequestBody CreateCampusRequest request) {
        CampusResponse response = campusService.createCampus(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<CampusResponse>builder()
                .code(1000)
                .message("Tạo cơ sở đào tạo thành công")
                .data(response)
                .build());
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải ảnh cơ sở đào tạo lên kho lưu trữ")
    public ResponseEntity<ApiResponse<String>> uploadCampusImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = fileStorageService.uploadMedia("campuses", file, "image");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(imageUrl));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin cơ sở đào tạo")
    public ResponseEntity<ApiResponse<CampusResponse>> updateCampus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCampusRequest request
    ) {
        CampusResponse response = campusService.updateCampus(id, request);
        return ResponseEntity.ok(ApiResponse.<CampusResponse>builder()
                .code(1000)
                .message("Cập nhật cơ sở đào tạo thành công")
                .data(response)
                .build());
    }

    @PutMapping("/{id}/geofence")
    @Operation(summary = "Cấu hình địa giới GPS Geofencing & Network IP cho cơ sở (CC05)")
    public ResponseEntity<ApiResponse<CampusResponse>> updateCampusGeofence(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCampusGeofenceRequest request
    ) {
        CampusResponse response = campusService.updateCampusGeofence(id, request);
        return ResponseEntity.ok(ApiResponse.<CampusResponse>builder()
                .code(1000)
                .message("Cập nhật cấu hình Geofencing & Network thành công")
                .data(response)
                .build());
    }

    @GetMapping("/my-ip")
    @Operation(summary = "Lấy địa chỉ IP mạng công cộng của thiết bị Admin (CC05)")
    public ResponseEntity<ApiResponse<PublicIpResponse>> getCurrentClientIp(HttpServletRequest request) {
        PublicIpResponse response = publicIpService.resolvePublicIp(request);
        return ResponseEntity.ok(ApiResponse.<PublicIpResponse>builder()
                .code(1000)
                .message("Lấy IP mạng công cộng thành công")
                .data(response)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mềm cơ sở đào tạo")
    public ResponseEntity<ApiResponse<Void>> deleteCampus(@PathVariable Long id) {
        campusService.deleteCampus(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(1000)
                .message("Xóa cơ sở đào tạo thành công")
                .build());
    }
}

