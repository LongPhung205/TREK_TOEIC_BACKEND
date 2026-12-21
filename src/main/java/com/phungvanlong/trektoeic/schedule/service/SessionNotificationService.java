package com.phungvanlong.trektoeic.schedule.service;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionNotificationService {

    private final JavaMailSender mailSender;
    private final CourseEnrollmentRepository enrollmentRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Async
    public void notifySessionAdjustment(ScheduledSession session, String adjustmentType, String note) {
        Long classId = session.getCourseClass().getId();
        List<CourseEnrollment> enrollments = enrollmentRepository
                .findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);

        if (enrollments.isEmpty()) {
            log.info("No confirmed students found for class id {} to notify about session adjustment {}", classId, session.getId());
            return;
        }

        String className = session.getCourseClass().getClassName();
        String classCode = session.getCourseClass().getClassCode();
        String date = session.getSessionDate().format(DATE_FMT);
        String shift = session.getStartTime().format(TIME_FMT) + " - " + session.getEndTime().format(TIME_FMT);
        String room = session.getClassroom() != null ? session.getClassroom().getCode() : "Online/LiveKit";
        String teacher = session.getTeacher() != null && session.getTeacher().getUserProfile() != null
                ? session.getTeacher().getUserProfile().getFullName()
                : "Giảng viên trung tâm";

        String subject;
        String actionTitle;

        switch (adjustmentType) {
            case "SUBSTITUTION" -> {
                subject = "[TREK TOEIC] Thông Báo Điều Chỉnh Giảng Viên - Lớp " + classCode;
                actionTitle = "PHÂN CÔNG GIẢNG VIÊN DẠY THAY";
            }
            case "RESCHEDULE" -> {
                subject = "[TREK TOEIC] Thông Báo Lịch Học Bù / Đổi Giờ - Lớp " + classCode;
                actionTitle = "LỊCH HỌC BÙ / ĐỔI GIỜ HỌC";
            }
            case "CANCEL" -> {
                subject = "[TREK TOEIC] Thông Báo Tạm Nghỉ Ca Học - Lớp " + classCode;
                actionTitle = "TẠM NGHỈ CA HỌC";
            }
            default -> {
                subject = "[TREK TOEIC] Cập Nhật Lịch Học - Lớp " + classCode;
                actionTitle = "ĐIỀU CHỈNH CA HỌC";
            }
        }

        for (CourseEnrollment enrollment : enrollments) {
            String studentEmail = enrollment.getStudentEmail();
            String studentName = enrollment.getStudentName();

            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(
                        message,
                        MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                        StandardCharsets.UTF_8.name()
                );

                helper.setTo(studentEmail);
                helper.setSubject(subject);

                String html = String.format("""
                    <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; padding: 20px; border: 1px solid #e2e8f0; border-radius: 8px;">
                        <h2 style="color: #1e40af; border-bottom: 2px solid #2563eb; padding-bottom: 8px;">TREK TOEIC - %s</h2>
                        <p>Xin chào <strong>%s</strong>,</p>
                        <p>Giáo vụ trung tâm xin gửi thông báo điều chỉnh ca học của lớp <strong>%s (%s)</strong> như sau:</p>
                        <div style="background: #f8fafc; padding: 14px; border-radius: 6px; border-left: 4px solid #2563eb; margin: 16px 0;">
                            <p style="margin: 4px 0;"><strong>Buổi học số:</strong> #%d</p>
                            <p style="margin: 4px 0;"><strong>Ngày học:</strong> %s</p>
                            <p style="margin: 4px 0;"><strong>Khung giờ:</strong> %s</p>
                            <p style="margin: 4px 0;"><strong>Phòng học:</strong> %s</p>
                            <p style="margin: 4px 0;"><strong>Giảng viên phụ trách:</strong> %s</p>
                            <p style="margin: 4px 0;"><strong>Ghi chú / Lý do:</strong> %s</p>
                        </div>
                        <p>Vui lòng sắp xếp thời gian tham gia lớp học đầy đủ. Nếu cần hỗ trợ thêm, bạn có thể liên hệ trực tiếp văn phòng giáo vụ.</p>
                        <p style="color: #64748b; font-size: 13px; margin-top: 24px;">Trân trọng,<br><strong>Phòng Đào Tạo & Quản Lý Học Vụ TREK TOEIC</strong></p>
                    </div>
                """, actionTitle, studentName, className, classCode, session.getSessionNumber(), date, shift, room, teacher, (note != null ? note : "Theo điều phối của trung tâm"));

                helper.setText(html, true);
                mailSender.send(message);
                log.info("Sent session adjustment email to {} for session id {}", studentEmail, session.getId());
            } catch (Exception e) {
                log.warn("Could not send session adjustment email to {}: {}", studentEmail, e.getMessage());
            }
        }
    }
}
