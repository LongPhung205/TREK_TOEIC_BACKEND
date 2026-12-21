package com.phungvanlong.trektoeic.schedule.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;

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
