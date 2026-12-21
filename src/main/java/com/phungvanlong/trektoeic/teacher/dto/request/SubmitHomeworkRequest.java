package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitHomeworkRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String submissionData;

    private Double score;
}

