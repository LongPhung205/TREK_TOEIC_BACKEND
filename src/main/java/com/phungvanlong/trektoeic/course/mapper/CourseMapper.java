package com.phungvanlong.trektoeic.course.mapper;

import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CurriculumLessonResponse;
import com.phungvanlong.trektoeic.course.dto.response.TeacherSummaryResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Collections;
import java.util.List;

@Mapper(componentModel = "spring")
public interface CourseMapper {

    @Mapping(target = "categoryNameEn", expression = "java(category.getCategoryNameEn() != null ? category.getCategoryNameEn() : category.getCategoryName())")
    CourseCategoryResponse toCategoryResponse(CourseCategory category);

    @Mapping(target = "courseId", source = "course.id")
    @Mapping(target = "courseName", source = "course.courseName")
    @Mapping(target = "courseNameEn", source = "course.courseNameEn")
    @Mapping(target = "originalFee", source = "course.originalFee")
    @Mapping(target = "discountedFee", source = "course.discountedFee")
    @Mapping(target = "courseBannerUrl", source = "course.bannerUrl")
    @Mapping(target = "bannerUrl", expression = "java(resolveBannerUrl(courseClass))")
    @Mapping(target = "teacherName", expression = "java(resolveTeacherName(courseClass))")
    @Mapping(target = "teacherAvatarUrl", source = "teacher.userProfile.avatarUrl")
    @Mapping(target = "teacherBio", source = "teacher.userProfile.bio")
    @Mapping(target = "firstSessionDate", source = "startDate")
    @Mapping(target = "maxStudents", expression = "java(safeInt(courseClass.getMaxStudents()))")
    @Mapping(target = "currentStudents", expression = "java(safeInt(courseClass.getCurrentStudents()))")
    @Mapping(target = "remainingSeats", expression = "java(Math.max(0, safeInt(courseClass.getMaxStudents()) - safeInt(courseClass.getCurrentStudents())))")
    CourseClassResponse toClassResponse(CourseClass courseClass);

    @Mapping(target = "categoryId", source = "course.category.id")
    @Mapping(target = "categoryName", source = "course.category.categoryName")
    @Mapping(target = "categoryNameEn", expression = "java(resolveCategoryNameEn(course))")
    @Mapping(target = "openClassesCount", source = "openClassesCount")
    @Mapping(target = "classes", source = "classes")
    CourseSummaryResponse toSummaryResponse(Course course, int openClassesCount, List<CourseClassResponse> classes);

    default CourseSummaryResponse toSummaryResponse(Course course, int openClassesCount) {
        return toSummaryResponse(course, openClassesCount, Collections.emptyList());
    }

    @Mapping(target = "categoryId", source = "course.category.id")
    @Mapping(target = "categoryName", source = "course.category.categoryName")
    @Mapping(target = "categoryNameEn", expression = "java(resolveCategoryNameEn(course))")
    @Mapping(target = "classes", source = "classes")
    CourseDetailResponse toDetailResponse(Course course, List<CourseClass> classes);

    @Mapping(target = "courseId", source = "course.id")
    CurriculumLessonResponse toCurriculumLessonResponse(CurriculumLesson lesson);

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "fullName", expression = "java(account.getUserProfile() != null ? account.getUserProfile().getFullName() : account.getEmail())")
    @Mapping(target = "avatarUrl", source = "account.userProfile.avatarUrl")
    @Mapping(target = "toeicScore", source = "profile.toeicScore")
    @Mapping(target = "specialization", source = "profile.specialization")
    TeacherSummaryResponse toTeacherSummaryResponse(Account account, TeacherProfile profile);

    default int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    default String resolveBannerUrl(CourseClass courseClass) {
        if (courseClass == null) return null;
        return courseClass.getBannerUrl() != null && !courseClass.getBannerUrl().isBlank()
                ? courseClass.getBannerUrl()
                : courseClass.getCourse() != null ? courseClass.getCourse().getBannerUrl() : null;
    }

    default String resolveTeacherName(CourseClass courseClass) {
        if (courseClass == null || courseClass.getTeacher() == null
                || courseClass.getTeacher().getUserProfile() == null) return null;
        return courseClass.getTeacher().getUserProfile().getFullName();
    }

    default String resolveCategoryNameEn(Course course) {
        return course == null || course.getCategory() == null ? null
                : course.getCategory().getCategoryNameEn() != null
                ? course.getCategory().getCategoryNameEn() : course.getCategory().getCategoryName();
    }
}
