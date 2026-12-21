package com.phungvanlong.trektoeic.enrollment.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum AcademicStatus {
    ACTIVE("Đang học"),
    AT_RISK("Nguy cơ bỏ học"),
    SUSPENDED("Bảo lưu"),
    DROPPED("Thôi học"),
    GRADUATED("Hoàn thành khóa học");

    private final String description;

    AcademicStatus(String description) {
        this.description = description;
    }
}

