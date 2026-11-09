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
public class CreateClassTransferRequest {
    @NotNull(message = "ID học viên không được để trống")
    private Long studentAccountId;

    @NotNull(message = "ID lớp học hiện tại không được để trống")
    private Long fromClassId;

    @NotNull(message = "ID lớp muốn chuyển đến không được để trống")
    private Long toClassId;

    @NotNull(message = "Lý do chuyển lớp không được để trống")
    private String requestReason;
}
