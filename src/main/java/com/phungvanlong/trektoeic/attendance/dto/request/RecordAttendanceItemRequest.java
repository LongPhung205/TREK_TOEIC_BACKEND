package com.phungvanlong.trektoeic.attendance.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordAttendanceItemRequest {

    @NotNull(message = "{validation.not_null}")
    private Long studentId;

    @NotNull(message = "{validation.not_null}")
    private String status; // 'PRESENT', 'ABSENT', 'EXCUSED', 'LATE'

    private String note;
}
