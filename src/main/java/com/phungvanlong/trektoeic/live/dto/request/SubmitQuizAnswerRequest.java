package com.phungvanlong.trektoeic.live.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitQuizAnswerRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^[A-Da-d]$", message = "{validation.quiz_option_format}")
    private String chosenOption;
}
