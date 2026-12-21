package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionImportBatchResponse {
    private Long id;
    private String batchCode;
    private String fileName;
    private String sourceType;
    private String series;
    private Short testNumber;
    private Integer totalRows;
    private Integer successfulRows;
    private Integer failedRows;
    private String errorLog;
    private String importedByName;
    private LocalDateTime importedAt;
}
