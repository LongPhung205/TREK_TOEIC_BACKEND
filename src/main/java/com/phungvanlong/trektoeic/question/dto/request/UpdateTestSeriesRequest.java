package com.phungvanlong.trektoeic.question.dto.request;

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
public class UpdateTestSeriesRequest {
    @NotBlank(message = "{validation.not_blank}")
    private String seriesName;
    private String category;
    private String imageUrl;
    private String description;
    private Integer targetYear;
}
