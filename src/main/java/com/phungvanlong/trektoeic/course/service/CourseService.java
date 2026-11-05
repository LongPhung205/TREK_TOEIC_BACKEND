package com.phungvanlong.trektoeic.course.service;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.CreateCourseRequest;
import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCourseRequest;
import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;
import com.phungvanlong.trektoeic.course.dto.response.TeacherSummaryResponse;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;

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

    CourseDetailResponse createCourse(CreateCourseRequest request);

    CourseDetailResponse updateCourse(Long courseId, UpdateCourseRequest request);

    void deleteCourse(Long courseId);

    CourseClassResponse createClass(Long courseId, CreateClassRequest request);

    CourseClassResponse updateClass(Long classId, UpdateClassRequest request);

    CourseClassResponse updateClassStatus(Long classId, ClassStatus status);

    void deleteClass(Long classId);

    List<TeacherSummaryResponse> getActiveTeachers();
}

