package com.phungvanlong.trektoeic.teacher.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
import com.phungvanlong.trektoeic.course.dto.response.ClassCurriculumFileResponse;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

@RestController
@RequestMapping({
    "/teacher/classes/{classId}/curriculum-file",
    "/api/v1/teacher/classes/{classId}/curriculum-file",
    "/api/teacher/classes/{classId}/curriculum-file"
})
@RequiredArgsConstructor
public class TeacherClassCurriculumFileController {

    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;
    private static final java.util.Set<String> ALLOWED_EXTENSIONS = java.util.Set.of("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx");

    private final CourseClassRepository courseClassRepository;
    private final FileStorageService fileStorageService;

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<ClassCurriculumFileResponse>> getCurriculumFile(@PathVariable Long classId) {
        CourseClass courseClass = getAuthorizedClass(classId);
        return ResponseEntity.ok(ApiResponse.success(toResponse(courseClass)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<ClassCurriculumFileResponse>> uploadCurriculumFile(
        @PathVariable Long classId,
        @RequestParam("file") MultipartFile file
    ) {
        CourseClass courseClass = getAuthorizedClass(classId);
        validateFile(file);

        String oldUrl = courseClass.getCurriculumFileUrl();
        String url = fileStorageService.uploadFile("teacher/class-curriculums/" + classId, file);
        String originalName = file.getOriginalFilename() == null ? "curriculum" : file.getOriginalFilename().replace('\\', '/');
        originalName = originalName.substring(originalName.lastIndexOf('/') + 1);
        courseClass.setCurriculumFileName(originalName);
        courseClass.setCurriculumFileUrl(url);
        courseClass.setCurriculumFileSize(file.getSize());
        courseClass.setCurriculumFileUpdatedAt(LocalDateTime.now());
        CourseClass saved = courseClassRepository.save(courseClass);

        if (oldUrl != null && !oldUrl.isBlank() && !oldUrl.equals(url)) {
            try {
                fileStorageService.deleteFile(oldUrl);
            } catch (RuntimeException ignored) {
                // The active file is already saved; an old storage object can be cleaned up later.
            }
        }
        return ResponseEntity.ok(ApiResponse.success(toResponse(saved)));
    }

    @DeleteMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteCurriculumFile(@PathVariable Long classId) {
        CourseClass courseClass = getAuthorizedClass(classId);
        String oldUrl = courseClass.getCurriculumFileUrl();
        courseClass.setCurriculumFileName(null);
        courseClass.setCurriculumFileUrl(null);
        courseClass.setCurriculumFileSize(null);
        courseClass.setCurriculumFileUpdatedAt(null);
        courseClassRepository.save(courseClass);
        if (oldUrl != null && !oldUrl.isBlank()) fileStorageService.deleteFile(oldUrl);
        return ResponseEntity.ok(ApiResponse.success("Curriculum file deleted", null));
    }

    private CourseClass getAuthorizedClass(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));
        if (!isAdmin() && !Objects.equals(courseClass.getTeacherId(), SecurityUtils.getCurrentUserId())) {
            throw new AccessDeniedException("You are not assigned to this class");
        }
        return courseClass;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Please choose a curriculum file");
        if (file.getSize() > MAX_FILE_SIZE)
            throw new IllegalArgumentException("Curriculum file must be 50 MB or smaller");
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = filename.lastIndexOf('.');
        String extension = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Allowed curriculum files: PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX");
        }
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private ClassCurriculumFileResponse toResponse(CourseClass courseClass) {
        if (courseClass.getCurriculumFileUrl() == null) return null;
        return ClassCurriculumFileResponse.builder()
            .name(courseClass.getCurriculumFileName())
            .url(courseClass.getCurriculumFileUrl())
            .size(courseClass.getCurriculumFileSize())
            .updatedAt(courseClass.getCurriculumFileUpdatedAt())
            .build();
    }
}
