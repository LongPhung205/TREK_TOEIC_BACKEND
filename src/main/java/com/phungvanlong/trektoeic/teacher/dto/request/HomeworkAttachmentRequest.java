package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.HomeworkAttachmentType;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkAttachmentRequest {
    private String name;
    private String url;
    private HomeworkAttachmentType type;
}
