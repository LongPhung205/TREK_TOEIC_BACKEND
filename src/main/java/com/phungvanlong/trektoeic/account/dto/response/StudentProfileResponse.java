package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfileResponse {

    private Integer placementScore;
    private Integer targetScore;
    private String currentLevel;
}

