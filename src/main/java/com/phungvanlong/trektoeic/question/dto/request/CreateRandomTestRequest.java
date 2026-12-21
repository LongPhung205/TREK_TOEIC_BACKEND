package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.TestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateRandomTestRequest {

    @NotBlank
    private String title;

    private String titleVi;

    private String series;

    private Short testNumber;

    private Short durationMinutes;

    private Short targetScore;

    @NotNull
    private TestType testType;

    private Short targetPart;

    private Map<Integer, Integer> partDistribution;

    private Map<DifficultyLevel, Integer> difficultyMix;
}
