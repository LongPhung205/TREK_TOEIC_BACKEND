package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherProfileResponse {

    private String teacherCode;
    private String specialization;
    private Integer toeicScore;
    private Integer experienceYears;
    private String certificateDetails;
}

