package com.phungvanlong.trektoeic.classroom.service;

import com.phungvanlong.trektoeic.classroom.dto.request.ClassroomFilterRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateClassroomRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomResponse;
import com.phungvanlong.trektoeic.classroom.dto.response.ClassroomStatsResponse;
import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ClassroomService {

    PageResponse<ClassroomResponse> getClassrooms(ClassroomFilterRequest filter, Pageable pageable);

    List<ClassroomResponse> getAvailableClassrooms(String campus, RoomType roomType, Integer minCapacity);

    ClassroomResponse getClassroomById(Long id);

    ClassroomResponse createClassroom(CreateClassroomRequest request);

    ClassroomResponse updateClassroom(Long id, UpdateClassroomRequest request);

    void deleteClassroom(Long id);

    ClassroomStatsResponse getStats();
}
