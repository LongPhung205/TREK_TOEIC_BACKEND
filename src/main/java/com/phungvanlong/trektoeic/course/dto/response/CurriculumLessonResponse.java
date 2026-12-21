package com.phungvanlong.trektoeic.course.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurriculumLessonResponse {

    private Long id;
    private Long courseId;
    private Integer sessionOrder;
    private String lessonTitle;
    private String targetSkills;
    private String lessonContent;
    private String materialsUrl;
    private String audioMaterialsUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

