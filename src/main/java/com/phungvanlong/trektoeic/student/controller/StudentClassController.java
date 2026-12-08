package com.phungvanlong.trektoeic.student.controller;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.student.dto.StudentClassResponse;
import com.phungvanlong.trektoeic.student.service.StudentClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/student/classes", "/api/v1/student/classes", "/api/student/classes"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentClassController {
    private final StudentClassService studentClassService;

    @GetMapping("/{classId}")
    public ResponseEntity<ApiResponse<StudentClassResponse>> getClassDetails(@PathVariable Long classId) {
        return ResponseEntity.ok(ApiResponse.success(studentClassService.getClassDetails(classId)));
    }
}
