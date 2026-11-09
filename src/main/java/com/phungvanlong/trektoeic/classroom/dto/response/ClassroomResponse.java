package com.phungvanlong.trektoeic.classroom.dto.response;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassroomResponse {

    private Long id;
    private String code;
    private String campus;
    private RoomType roomType;
    private Integer capacity;
    private List<String> equipmentTags;
    private ClassroomStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
