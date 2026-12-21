package com.phungvanlong.trektoeic.classroom.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomStatsResponse;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Collections;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ClassroomMapper {

    ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    System.Logger LOGGER = System.getLogger(ClassroomMapper.class.getName());

    @Mapping(target = "code", expression = "java(normalizeCode(request.getCode()))")
    @Mapping(target = "equipmentTags", expression = "java(serializeTags(request.getEquipmentTags()))")
    @Mapping(target = "status", expression = "java(com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus.AVAILABLE)")
    Classroom toEntity(CreateClassroomRequest request);

    @Mapping(target = "equipmentTags", expression = "java(parseTags(classroom.getEquipmentTags()))")
    ClassroomResponse toResponse(Classroom classroom);

    ClassroomStatsResponse toStatsResponse(long totalRooms, long availableRooms,
                                           long maintenanceRooms, long totalCapacity);

    default String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase();
    }

    default String serializeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return "[]";
        try {
            return OBJECT_MAPPER.writeValueAsString(tags);
        } catch (Exception exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not serialize classroom equipment tags", exception);
            return "[]";
        }
    }

    default List<String> parseTags(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank()) return Collections.emptyList();
        try {
            return OBJECT_MAPPER.readValue(tagsJson, new TypeReference<List<String>>() {});
        } catch (Exception exception) {
            return Collections.emptyList();
        }
    }
}
