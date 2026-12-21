package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePassageWithQuestionsRequest {

    private String passageCode;

    @NotNull
    @Min(1)
    @Max(7)
    private Short partNumber;

    private String passageTitle;

    private String passageText;

    private String audioUrl;

    private List<String> imageUrls;

    private PassageType passageType;

    @NotEmpty
    @Valid
    private List<CreateGroupedQuestionRequest> questions;
}
