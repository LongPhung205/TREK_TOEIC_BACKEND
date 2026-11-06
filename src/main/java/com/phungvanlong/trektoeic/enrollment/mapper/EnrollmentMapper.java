package com.phungvanlong.trektoeic.enrollment.mapper;

import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting CourseEnrollment entity to EnrollmentResponse DTO.
 */
@Component
public class EnrollmentMapper {

    public EnrollmentResponse toResponse(CourseEnrollment enrollment) {
        if (enrollment == null) {
            return null;
        }

        CourseClass courseClass = enrollment.getCourseClass();
        Course course = courseClass != null ? courseClass.getCourse() : null;

        return EnrollmentResponse.builder()
                .id(enrollment.getId())
                .enrollmentCode(enrollment.getEnrollmentCode())
                .courseId(course != null ? course.getId() : null)
                .courseName(course != null ? course.getCourseName() : null)
                .classId(courseClass != null ? courseClass.getId() : null)
                .classCode(courseClass != null ? courseClass.getClassCode() : null)
                .className(courseClass != null ? courseClass.getClassName() : null)
                .learningFormat(courseClass != null ? courseClass.getLearningFormat() : null)
                .scheduleText(courseClass != null ? courseClass.getScheduleText() : null)
                .roomOrLink(courseClass != null ? courseClass.getRoomOrLink() : null)
                .startDate(courseClass != null ? courseClass.getStartDate() : null)
                .studentName(enrollment.getStudentName())
                .studentPhone(enrollment.getStudentPhone())
                .studentEmail(enrollment.getStudentEmail())
                .originalFee(enrollment.getOriginalFee())
                .discountAmount(enrollment.getDiscountAmount())
                .finalFee(enrollment.getFinalFee())
                .voucherCode(enrollment.getVoucher() != null ? enrollment.getVoucher().getVoucherCode() : null)
                .status(enrollment.getStatus())
                .holdExpiresAt(enrollment.getHoldExpiresAt())
                .note(enrollment.getNote())
                .createdAt(enrollment.getCreatedAt())
                .build();
    }
}

