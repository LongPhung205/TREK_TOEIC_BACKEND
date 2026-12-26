package com.phungvanlong.trektoeic.learning.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRemediationPlanRequest {

    @NotNull
    @Min(1)
    private Long baselineAttemptId;

    @NotNull
    @Min(1)
    @Max(90)
    private Integer targetDays;

    private List<AvailabilitySlotRequest> weeklyAvailabilitySlots;

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AvailabilitySlotRequest {
        @NotNull private DayOfWeek dayOfWeek;
        @NotNull private LocalTime startTime;
        @Min(15) @Max(480) private Integer durationMinutes;
    }
}
