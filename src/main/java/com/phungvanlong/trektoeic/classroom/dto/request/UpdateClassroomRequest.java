package com.phungvanlong.trektoeic.classroom.dto.request;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateClassroomRequest {

    @NotNull(message = "Cơ sở không được để trống")
    private Campus campus;

    @NotNull(message = "Loại phòng học không được để trống")
    private RoomType roomType;

    @NotNull(message = "Sức chứa không được để trống")
    @Min(value = 1, message = "Sức chứa tối thiểu là 1")
    @Max(value = 500, message = "Sức chứa tối đa là 500")
    private Integer capacity;

    private List<String> equipmentTags;

    @NotNull(message = "Trạng thái phòng học không được để trống")
    private ClassroomStatus status;
}
