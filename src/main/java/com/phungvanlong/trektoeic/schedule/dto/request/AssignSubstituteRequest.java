package com.phungvanlong.trektoeic.schedule.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSubstituteRequest {
    @NotNull(message = "ID giảng viên dạy thay không được để trống")
    private Long substituteTeacherId;
    private String reason;
}
