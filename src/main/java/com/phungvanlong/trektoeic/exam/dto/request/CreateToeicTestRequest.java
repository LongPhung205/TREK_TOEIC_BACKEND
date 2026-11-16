package com.phungvanlong.trektoeic.exam.dto.request;

import com.phungvanlong.trektoeic.exam.enums.TestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateToeicTestRequest {

    private String testCode;

    @NotBlank
    private String title;

    private String titleVi;

    @NotNull
    private TestType testType;

    private Short targetPart;

    private Short totalQuestions;

    private Short durationMinutes;

    private Short targetScore;

    private String series;

    private Short testNumber;

    private String audioFullUrl;
}
