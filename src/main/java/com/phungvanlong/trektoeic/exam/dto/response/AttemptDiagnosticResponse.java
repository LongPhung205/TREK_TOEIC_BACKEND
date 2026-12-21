package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttemptDiagnosticResponse {

    private Long attemptId;
    private List<PartDiagnosticDto> parts;
    private List<DiagnosticGroupDto> wrongGroups;
    private List<DiagnosticGroupDto> questionTypeGroups;
}
