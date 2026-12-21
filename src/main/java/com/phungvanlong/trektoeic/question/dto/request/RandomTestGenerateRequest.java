package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.TestType;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RandomTestGenerateRequest {

    private TestType testType;
    private Short targetPart;
    private String series;
    private Map<Integer, Integer> partDistribution;
    private Map<DifficultyLevel, Integer> difficultyMix;
}
