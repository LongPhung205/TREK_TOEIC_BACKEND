package com.phungvanlong.trektoeic.course.mapper;

import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Entity to DTO mapper for Course domain.
 */
@Component
public class CourseMapper {

    public CourseCategoryResponse toCategoryResponse(CourseCategory category) {
        if (category == null) {
            return null;
        }
        return CourseCategoryResponse.builder()
                .id(category.getId())
                .categoryCode(category.getCategoryCode())
                .categoryName(category.getCategoryName())
                .categoryNameEn(category.getCategoryNameEn() != null ? category.getCategoryNameEn() : category.getCategoryName())
                .description(category.getDescription())
                .build();
    }

    public CourseClassResponse toClassResponse(CourseClass courseClass) {
        if (courseClass == null) {
            return null;
        }
        int max = courseClass.getMaxStudents() != null ? courseClass.getMaxStudents() : 0;
        int current = courseClass.getCurrentStudents() != null ? courseClass.getCurrentStudents() : 0;
        int remaining = Math.max(0, max - current);

        String teacherName = null;
        String teacherAvatarUrl = null;
        String teacherBio = null;
        if (courseClass.getTeacher() != null && courseClass.getTeacher().getUserProfile() != null) {
            teacherName = courseClass.getTeacher().getUserProfile().getFullName();
            teacherAvatarUrl = courseClass.getTeacher().getUserProfile().getAvatarUrl();
            teacherBio = courseClass.getTeacher().getUserProfile().getBio();
        }

        return CourseClassResponse.builder()
                .id(courseClass.getId())
                .courseId(courseClass.getCourse() != null ? courseClass.getCourse().getId() : null)
                .courseName(courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : null)
                .courseNameEn(courseClass.getCourse() != null ? courseClass.getCourse().getCourseNameEn() : null)
                .originalFee(courseClass.getCourse() != null ? courseClass.getCourse().getOriginalFee() : null)
                .discountedFee(courseClass.getCourse() != null ? courseClass.getCourse().getDiscountedFee() : null)
                .courseBannerUrl(courseClass.getCourse() != null ? courseClass.getCourse().getBannerUrl() : null)
                .bannerUrl(courseClass.getBannerUrl() != null && !courseClass.getBannerUrl().isBlank() ? courseClass.getBannerUrl() : (courseClass.getCourse() != null ? courseClass.getCourse().getBannerUrl() : null))
                .teacherId(courseClass.getTeacherId())
                .teacherName(teacherName)
                .teacherAvatarUrl(teacherAvatarUrl)
                .teacherBio(teacherBio)
                .classCode(courseClass.getClassCode())
                .className(courseClass.getClassName())
                .classNameEn(courseClass.getClassNameEn())
                .learningFormat(courseClass.getLearningFormat())
                .scheduleText(courseClass.getScheduleText())
                .roomOrLink(courseClass.getRoomOrLink())
                .startDate(courseClass.getStartDate())
                .firstSessionDate(courseClass.getStartDate())
                .endDate(courseClass.getEndDate())
                .maxStudents(max)
                .currentStudents(current)
                .remainingSeats(remaining)
                .status(courseClass.getStatus())
                .build();
    }

    public CourseSummaryResponse toSummaryResponse(Course course, int openClassesCount) {
        return toSummaryResponse(course, openClassesCount, Collections.emptyList());
    }

    public CourseSummaryResponse toSummaryResponse(Course course, int openClassesCount, List<CourseClassResponse> classes) {
        if (course == null) {
            return null;
        }
        return CourseSummaryResponse.builder()
                .id(course.getId())
                .courseCode(course.getCourseCode())
                .courseName(course.getCourseName())
                .courseNameEn(course.getCourseNameEn())
                .categoryId(course.getCategory() != null ? course.getCategory().getId() : null)
                .categoryName(course.getCategory() != null ? course.getCategory().getCategoryName() : null)
                .categoryNameEn(course.getCategory() != null ? (course.getCategory().getCategoryNameEn() != null ? course.getCategory().getCategoryNameEn() : course.getCategory().getCategoryName()) : null)
                .targetScore(course.getTargetScore())
                .durationWeeks(course.getDurationWeeks())
                .totalSessions(course.getTotalSessions())
                .originalFee(course.getOriginalFee())
                .discountedFee(course.getDiscountedFee())
                .bannerUrl(course.getBannerUrl())
                .status(course.getStatus())
                .openClassesCount(openClassesCount)
                .classes(classes != null ? classes : Collections.emptyList())
                .build();
    }

    public CourseDetailResponse toDetailResponse(Course course, List<CourseClass> classes) {
        if (course == null) {
            return null;
        }
        List<CourseClassResponse> classResponses = new ArrayList<>();
        if (classes != null) {
            classResponses = classes.stream()
                    .map(this::toClassResponse)
                    .collect(Collectors.toList());
        }

        return CourseDetailResponse.builder()
                .id(course.getId())
                .courseCode(course.getCourseCode())
                .courseName(course.getCourseName())
                .courseNameEn(course.getCourseNameEn())
                .categoryId(course.getCategory() != null ? course.getCategory().getId() : null)
                .categoryName(course.getCategory() != null ? course.getCategory().getCategoryName() : null)
                .categoryNameEn(course.getCategory() != null ? (course.getCategory().getCategoryNameEn() != null ? course.getCategory().getCategoryNameEn() : course.getCategory().getCategoryName()) : null)
                .targetScore(course.getTargetScore())
                .durationWeeks(course.getDurationWeeks())
                .totalSessions(course.getTotalSessions())
                .originalFee(course.getOriginalFee())
                .discountedFee(course.getDiscountedFee())
                .bannerUrl(course.getBannerUrl())
                .syllabus(course.getSyllabus())
                .status(course.getStatus())
                .classes(classResponses)
                .build();
    }
}

