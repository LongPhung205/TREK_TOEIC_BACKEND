package com.phungvanlong.trektoeic.classroom.dto.request;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassroomFilterRequest {

    private String keyword;
    private Campus campus;
    private RoomType roomType;
    private ClassroomStatus status;
    private Integer minCapacity;
}
