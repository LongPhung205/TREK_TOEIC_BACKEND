package com.phungvanlong.trektoeic.teacher.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitHomeworkRequest {

    @NotBlank(message = "Dữ liệu bài làm không được để trống")
    private String submissionData;

    private Double score;
}

