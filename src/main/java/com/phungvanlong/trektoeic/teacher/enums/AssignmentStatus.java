package com.phungvanlong.trektoeic.teacher.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum AssignmentStatus {
    DRAFT("Bản nháp"),
    PUBLISHED("Đã phát hành"),
    CLOSED("Đã đóng nộp bài");

    private final String description;

    AssignmentStatus(String description) {
        this.description = description;
    }
}

