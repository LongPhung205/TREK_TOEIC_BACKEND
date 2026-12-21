package com.phungvanlong.trektoeic.classroom.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateClassroomRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String campus;

    @NotNull(message = "{validation.not_null}")
    private RoomType roomType;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 500, message = "{validation.max_value}")
    private Integer capacity;

    private List<String> equipmentTags;

    @NotNull(message = "{validation.not_null}")
    private ClassroomStatus status;
}
