package com.phungvanlong.trektoeic.exam.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartPracticeRequest {

    @NotNull(message = "testId không được để trống")
    private Long testId;

    @NotEmpty(message = "Danh sách câu hỏi luyện tập không được để trống")
    private List<Long> questionIds;
}
