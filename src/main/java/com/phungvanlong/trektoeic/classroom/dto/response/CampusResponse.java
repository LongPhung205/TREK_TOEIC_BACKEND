package com.phungvanlong.trektoeic.classroom.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CampusResponse {
    private Long id;
    private String code;
    private String name;
    private String address;
    private String phone;
    private String status;
    private Long classroomCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

