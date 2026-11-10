package com.phungvanlong.trektoeic.live.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLiveQuizRequest {

    @NotNull(message = "TOEIC Part number is required (1-4)")
    @Min(value = 1, message = "Part number must be between 1 and 4")
    @Max(value = 4, message = "Part number must be between 1 and 4")
    @Builder.Default
    private Short partNumber = 1;

    private String questionText;

    private String audioUrl;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    @NotBlank(message = "Correct option is required")
    @Pattern(regexp = "^[A-Da-d]$", message = "Correct option must be A, B, C, or D")
    private String correctOption;
}
