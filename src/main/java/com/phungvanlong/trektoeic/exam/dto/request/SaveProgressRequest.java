package com.phungvanlong.trektoeic.exam.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request payload for auto-saving answers to Redis during an exam.
 * Note: remainingSeconds is intentionally omitted; the server calculates time remaining
 * based on startedAt to prevent client-side time manipulation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveProgressRequest {

    private List<StudentAnswerDto> answers;
}
