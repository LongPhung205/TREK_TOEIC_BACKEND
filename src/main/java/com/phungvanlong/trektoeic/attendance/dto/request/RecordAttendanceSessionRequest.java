package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordAttendanceSessionRequest {

    @NotNull(message = "{validation.not_null}")
    private Integer sessionNumber;

    private List<RecordAttendanceItemRequest> attendances;
}
