package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherProfileSummaryResponse {

    private Long accountId;
    private String email;
    private String fullName;
    private String avatarUrl;
    private String phoneNumber;
    private String teacherCode;
    private String specialization;
    private Integer toeicScore;
    private Integer experienceYears;
    private String certificateDetails;
}
