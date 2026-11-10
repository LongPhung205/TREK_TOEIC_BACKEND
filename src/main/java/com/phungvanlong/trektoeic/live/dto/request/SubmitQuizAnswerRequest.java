package com.phungvanlong.trektoeic.live.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitQuizAnswerRequest {

    @NotBlank(message = "Chosen option is required")
    @Pattern(regexp = "^[A-Da-d]$", message = "Chosen option must be A, B, C, or D")
    private String chosenOption;
}
