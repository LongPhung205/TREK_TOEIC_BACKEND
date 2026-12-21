package com.phungvanlong.trektoeic.classroom.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassroomFilterRequest {

    private String keyword;
    private String campus;
    private RoomType roomType;
    private ClassroomStatus status;
    private Integer minCapacity;
}
