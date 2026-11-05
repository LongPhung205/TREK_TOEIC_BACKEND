package com.phungvanlong.trektoeic.course.service;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;

import java.util.List;

/**
 * Service interface for Course catalog and Scheduled Classes management.
 */
public interface CourseService {

    List<CourseCategoryResponse> getAllCategories();

    PageResponse<CourseSummaryResponse> getCourses(CourseFilterRequest filter);

    CourseDetailResponse getCourseDetail(Long id);

    List<CourseClassResponse> getCourseClasses(Long courseId);

    CourseClassResponse getClassDetail(Long classId);
}

