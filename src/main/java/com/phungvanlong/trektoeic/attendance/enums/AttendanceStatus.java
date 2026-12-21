package com.phungvanlong.trektoeic.attendance.enums;

import lombok.*;
import lombok.Getter;

@Getter
public enum AttendanceStatus {
    PRESENT("Có mặt"),
    ABSENT_UNEXCUSED("Vắng không phép"),
    ABSENT_EXCUSED("Vắng có phép"),
    LATE("Đi muộn"),
    LEFT_EARLY("Về sớm");

    private final String description;

    AttendanceStatus(String description) {
        this.description = description;
    }
}

