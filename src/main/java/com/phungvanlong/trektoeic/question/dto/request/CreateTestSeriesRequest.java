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
public class CreateTestSeriesRequest {
    private String seriesCode;
    @NotBlank(message = "Tên bộ đề không được để trống")
    private String seriesName;
    private String category;
    private String imageUrl;
    private String description;
    private Integer targetYear;
}
