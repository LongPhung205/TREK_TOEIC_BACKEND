package com.phungvanlong.trektoeic.course.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.common.constant.PaginationConstants;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

/**
 * Filter and pagination query parameters for Course catalog.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseFilterRequest {

    private String keyword;
    private Long courseId;
    private Integer targetScore;
    private Long categoryId;
    private LearningFormat learningFormat;

    private boolean upcomingOnly;

    @Builder.Default
    private int page = PaginationConstants.DEFAULT_PAGE_NUMBER_INT;

    @Builder.Default
    private int size = PaginationConstants.DEFAULT_PAGE_SIZE_INT;

    @Builder.Default
    private String sortBy = PaginationConstants.DEFAULT_SORT_BY;

    @Builder.Default
    private String sortDir = PaginationConstants.DEFAULT_SORT_DIRECTION;
}

