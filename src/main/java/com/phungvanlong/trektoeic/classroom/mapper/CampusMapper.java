package com.phungvanlong.trektoeic.classroom.mapper;

import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CampusMapper {

    @Mapping(target = "classroomCount", source = "classroomCount")
    CampusResponse toCampusResponse(CampusEntity campus, long classroomCount);
}
