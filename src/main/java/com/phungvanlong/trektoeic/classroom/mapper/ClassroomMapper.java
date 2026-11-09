package com.phungvanlong.trektoeic.classroom.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClassroomMapper {

    private final ObjectMapper objectMapper;

    public Classroom toEntity(CreateClassroomRequest request) {
        if (request == null) {
            return null;
        }

        String tagsJson = "[]";
        if (request.getEquipmentTags() != null && !request.getEquipmentTags().isEmpty()) {
            try {
                tagsJson = objectMapper.writeValueAsString(request.getEquipmentTags());
            } catch (Exception e) {
                log.warn("Lỗi serialize equipmentTags sang JSON: {}", e.getMessage());
            }
        }

        return Classroom.builder()
                .code(request.getCode().trim().toUpperCase())
                .campus(request.getCampus())
                .roomType(request.getRoomType())
                .capacity(request.getCapacity())
                .equipmentTags(tagsJson)
                .status(ClassroomStatus.AVAILABLE)
                .build();
    }

    public ClassroomResponse toResponse(Classroom classroom) {
        if (classroom == null) {
            return null;
        }

        List<String> tags = Collections.emptyList();
        if (classroom.getEquipmentTags() != null && !classroom.getEquipmentTags().isBlank()) {
            try {
                tags = objectMapper.readValue(classroom.getEquipmentTags(), new TypeReference<List<String>>() {});
            } catch (Exception e) {
                tags = new ArrayList<>();
            }
        }

        return ClassroomResponse.builder()
                .id(classroom.getId())
                .code(classroom.getCode())
                .campus(classroom.getCampus())
                .roomType(classroom.getRoomType())
                .capacity(classroom.getCapacity())
                .equipmentTags(tags)
                .status(classroom.getStatus())
                .createdAt(classroom.getCreatedAt())
                .updatedAt(classroom.getUpdatedAt())
                .build();
    }
}
