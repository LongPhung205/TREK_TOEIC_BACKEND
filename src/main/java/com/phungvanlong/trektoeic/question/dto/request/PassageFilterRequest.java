package com.phungvanlong.trektoeic.question.dto.request;

import com.phungvanlong.trektoeic.question.enums.PassageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PassageFilterRequest {

    private Short partNumber;
    private PassageType passageType;
    private String keyword;
}
