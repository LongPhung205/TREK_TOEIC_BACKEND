package com.phungvanlong.trektoeic.teacher.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkTestPartRequest {
    @NotNull
    private Long testId;

    @NotNull
    @Min(1)
    @Max(7)
    private Short partNumber;
}
