package com.phungvanlong.trektoeic.classroom.dto.request;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClassroomRequest {

    @NotBlank(message = "Mã phòng học không được để trống")
    @Size(max = 50, message = "Mã phòng học tối đa 50 ký tự")
    private String code;

    @NotBlank(message = "Cơ sở không được để trống")
    private String campus;

    @NotNull(message = "Loại phòng học không được để trống")
    private RoomType roomType;

    @NotNull(message = "Sức chứa không được để trống")
    @Min(value = 1, message = "Sức chứa tối thiểu là 1")
    @Max(value = 500, message = "Sức chứa tối đa là 500")
    private Integer capacity;

    private List<String> equipmentTags;
}
