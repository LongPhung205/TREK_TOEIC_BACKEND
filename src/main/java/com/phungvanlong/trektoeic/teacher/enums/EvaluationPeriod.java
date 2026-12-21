package com.phungvanlong.trektoeic.teacher.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum EvaluationPeriod {
    MID_TERM("Đánh giá giữa kỳ"),
    FINAL("Đánh giá cuối kỳ"),
    MONTHLY("Đánh giá hàng tháng");

    private final String description;

    EvaluationPeriod(String description) {
        this.description = description;
    }
}

