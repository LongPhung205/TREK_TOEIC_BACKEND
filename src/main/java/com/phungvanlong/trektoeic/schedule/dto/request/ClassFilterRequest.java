package com.phungvanlong.trektoeic.schedule.dto.request;

import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassFilterRequest {

    private String keyword;
    private Long courseId;
    private Long teacherId;
    private ClassStatus status;
    private LearningFormat learningFormat;
}
