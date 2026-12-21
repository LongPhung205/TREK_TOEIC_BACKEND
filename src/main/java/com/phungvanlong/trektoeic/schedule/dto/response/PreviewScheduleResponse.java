package com.phungvanlong.trektoeic.schedule.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewScheduleResponse {

    private int totalSessions;
    private LocalDate startDate;
    private LocalDate calculatedEndDate;
    private List<ScheduledSessionResponse> sessions;
    private List<SkippedHolidayDto> skippedHolidays;
}
