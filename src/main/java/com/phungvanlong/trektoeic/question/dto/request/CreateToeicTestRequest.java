package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.TestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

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

    private Long seriesId;

    private Short testNumber;

    private String audioFullUrl;

    private String imageUrl;
}
