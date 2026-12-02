package com.phungvanlong.trektoeic.question.dto.request;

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
public class UpdateToeicTestRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String title;

    private String titleVi;

    private String series;

    private Long seriesId;

    private Short durationMinutes;

    private Short targetScore;

    private Short testNumber;

    private String imageUrl;

    private String audioFullUrl;
}
