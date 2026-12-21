package com.phungvanlong.trektoeic.teacher.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum SubmissionStatus {
    SUBMITTED("Đã nộp bài"),
    GRADED("Đã chấm điểm"),
    RESUBMIT_REQUESTED("Yêu cầu làm lại");

    private final String description;

    SubmissionStatus(String description) {
        this.description = description;
    }
}

