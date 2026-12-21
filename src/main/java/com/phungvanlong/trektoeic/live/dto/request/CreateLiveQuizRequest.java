package com.phungvanlong.trektoeic.live.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLiveQuizRequest {

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 4, message = "{validation.max_value}")
    @Builder.Default
    private Short partNumber = 1;

    private String questionText;

    private String audioUrl;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^[A-Da-d]$", message = "{validation.quiz_option_format}")
    private String correctOption;
}
