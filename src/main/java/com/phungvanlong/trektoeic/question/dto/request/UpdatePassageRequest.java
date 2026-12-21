package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.PassageType;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePassageRequest {

    private String passageTitle;
    private String passageText;
    private String audioUrl;
    private List<String> imageUrls;
    private PassageType passageType;
}
