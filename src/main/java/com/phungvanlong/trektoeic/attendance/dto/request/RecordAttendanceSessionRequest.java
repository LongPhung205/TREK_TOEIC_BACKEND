package com.phungvanlong.trektoeic.attendance.dto.request;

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
public class RecordAttendanceSessionRequest {

    @NotNull(message = "Số thứ tự buổi học không được để trống")
    private Integer sessionNumber;

    private List<RecordAttendanceItemRequest> attendances;
}
