package com.phungvanlong.trektoeic.schedule.dto.response;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailableClassroomDto {
    private Long id;
    private String code;
    private String campus;
    private Integer capacity;
    private RoomType roomType;
}
