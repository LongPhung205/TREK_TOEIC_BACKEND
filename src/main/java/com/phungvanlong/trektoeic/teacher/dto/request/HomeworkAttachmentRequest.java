package com.phungvanlong.trektoeic.teacher.dto.request;

import com.phungvanlong.trektoeic.teacher.enums.HomeworkAttachmentType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkAttachmentRequest {
    private String name;
    private String url;
    private HomeworkAttachmentType type;
}
