package com.phungvanlong.trektoeic.teacher.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1/teacher/classes/{classId}/materials")
@RequiredArgsConstructor
public class TeacherClassMaterialController {

    private final FileStorageService fileStorageService;
    private final CourseClassRepository courseClassRepository;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> uploadClassMaterial(
        @PathVariable Long classId,
        @RequestParam("file") MultipartFile file,
        @RequestParam(defaultValue = "false") boolean privateFile
    ) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));
        if (!isAdmin() && !Objects.equals(courseClass.getTeacherId(), SecurityUtils.getCurrentUserId())) {
            throw new AccessDeniedException("You are not assigned to this class");
        }

        String fileUrl = privateFile
            ? fileStorageService.uploadPrivateFile("homework/answer-keys/" + classId, file)
            : fileStorageService.uploadFile("teacher/class-materials/" + classId, file);
        return ResponseEntity.ok(ApiResponse.success("Class material uploaded", fileUrl));
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
