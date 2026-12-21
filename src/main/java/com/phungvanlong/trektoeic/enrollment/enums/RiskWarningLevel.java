package com.phungvanlong.trektoeic.enrollment.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum RiskWarningLevel {
    NORMAL("Bình thường"),
    WARNING_ATTENDANCE("Cảnh báo vắng học"),
    WARNING_HOMEWORK("Cảnh báo nợ bài tập"),
    CRITICAL("Nguy cơ bỏ học cao");

    private final String description;

    RiskWarningLevel(String description) {
        this.description = description;
    }
}

