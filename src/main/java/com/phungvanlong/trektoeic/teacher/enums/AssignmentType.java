package com.phungvanlong.trektoeic.teacher.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum AssignmentType {
    TOEIC_PRACTICE("Luyện đề trắc nghiệm"),
    VOCAB_DICTATION("Nghe chép chính tả"),
    MINI_TEST("Bài kiểm tra Mini-Test"),
    ESSAY("Viết đoạn văn / Tự luận");

    private final String description;

    AssignmentType(String description) {
        this.description = description;
    }
}

