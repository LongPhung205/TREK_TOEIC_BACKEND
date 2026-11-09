package com.phungvanlong.trektoeic.student.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeStudyRequest {
    @NotNull(message = "ID lớp học mới tiếp nhận không được để trống")
    private Long resumedClassId;

    private String note;
}
