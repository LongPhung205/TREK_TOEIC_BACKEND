package com.phungvanlong.trektoeic.teacher.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.HomeworkAttachmentType;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkAttachment {
    @Column(name = "file_name", nullable = false, length = 255)
    private String name;

    @Column(name = "file_url", nullable = false, length = 1000)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "attachment_type", nullable = false, length = 20)
    private HomeworkAttachmentType type;
}
