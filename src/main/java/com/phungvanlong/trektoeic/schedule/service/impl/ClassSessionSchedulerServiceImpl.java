package com.phungvanlong.trektoeic.schedule.service.impl;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.VietnamHolidayService;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ClassScheduleRepository;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassSessionSchedulerServiceImpl implements ClassSessionSchedulerService {

    private final CourseClassRepository courseClassRepository;
    private final ClassScheduleRepository classScheduleRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final VietnamHolidayService holidayService;
    private final ScheduleConflictValidator conflictValidator;

    @Override
    public List<ScheduledSession> generatePreviewSessions(CourseClass courseClass, List<ClassSchedule> schedules, int totalSessions) {
        if (courseClass == null || schedules == null || schedules.isEmpty() || totalSessions <= 0) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Thông tin lớp học hoặc cấu hình lịch không hợp lệ");
        }

        // Sắp xếp các ca học trong tuần theo thứ và giờ bắt đầu
        List<ClassSchedule> sortedSchedules = new ArrayList<>(schedules);
        sortedSchedules.sort(Comparator.comparingInt(ClassSchedule::getDayOfWeek)
                .thenComparing(ClassSchedule::getStartTime));

        // Group lịch theo thứ (2..8)
        Map<Integer, List<ClassSchedule>> schedulesByDayOfWeek = new HashMap<>();
        for (ClassSchedule schedule : sortedSchedules) {
            schedulesByDayOfWeek.computeIfAbsent(schedule.getDayOfWeek(), k -> new ArrayList<>()).add(schedule);
        }

        List<ScheduledSession> generatedSessions = new ArrayList<>();
        LocalDate currentDate = courseClass.getStartDate();
        int sessionCount = 0;

        // Vòng lặp duyệt từng ngày kể từ startDate cho đến khi đủ số buổi totalSessions
        // Giới hạn an toàn tối đa 365 ngày để tránh lặp vô tận
        int daysScanned = 0;
        int maxScanDays = 365;

        while (sessionCount < totalSessions && daysScanned < maxScanDays) {
            // Chuyển đổi java.time.DayOfWeek (1 = Monday .. 7 = Sunday) sang chuẩn VN (2 = Thứ Hai .. 8 = Chủ Nhật)
            int vnDayOfWeek = currentDate.getDayOfWeek().getValue() + 1;

            // Kiểm tra nếu ngày này rơi vào ngày nghỉ lễ Dương lịch, Âm lịch hoặc ngày nghỉ bù
            boolean isHoliday = holidayService.isHoliday(currentDate);

            if (!isHoliday && schedulesByDayOfWeek.containsKey(vnDayOfWeek)) {
                List<ClassSchedule> daySchedules = schedulesByDayOfWeek.get(vnDayOfWeek);
                for (ClassSchedule schedule : daySchedules) {
                    if (sessionCount >= totalSessions) {
                        break;
                    }

                    sessionCount++;
                    ScheduledSession session = ScheduledSession.builder()
                            .courseClass(courseClass)
                            .sessionNumber(sessionCount)
                            .sessionDate(currentDate)
                            .startTime(schedule.getStartTime())
                            .endTime(schedule.getEndTime())
                            .classroom(schedule.getDefaultClassroom())
                            .teacher(courseClass.getTeacher())
                            .isSubstitute(false)
                            .originalTeacher(null)
                            .sessionType(SessionType.REGULAR)
                            .status(SessionStatus.SCHEDULED)
                            .livekitRoomName(courseClass.getClassCode() + "-SESSION-" + sessionCount)
                            .build();

                    generatedSessions.add(session);
                }
            }

            currentDate = currentDate.plusDays(1);
            daysScanned++;
        }

        if (sessionCount < totalSessions) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    String.format("Không thể xếp đủ %d buổi học trong vòng 365 ngày kể từ ngày khai giảng", totalSessions));
        }

        return generatedSessions;
    }

    @Override
    @Transactional
    public List<ScheduledSession> generateAndPersistSessions(Long classId, List<ClassSchedule> schedules) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        int totalSessions = (courseClass.getCourse() != null && courseClass.getCourse().getTotalSessions() != null)
                ? courseClass.getCourse().getTotalSessions()
                : 24;

        // 1. Sinh danh sách buổi học tự động
        List<ScheduledSession> sessions = generatePreviewSessions(courseClass, schedules, totalSessions);

        // 2. Chốt chặn kiểm tra xung đột phòng và giảng viên trước khi ghi nhận
        for (ScheduledSession session : sessions) {
            if (session.getClassroom() != null) {
                // Kiểm tra sức chứa
                conflictValidator.validateRoomCapacity(session.getClassroom(), courseClass.getMaxStudents());
                // Kiểm tra trùng phòng
                conflictValidator.validateRoomAvailability(
                        session.getClassroom().getId(),
                        session.getSessionDate(),
                        session.getStartTime(),
                        session.getEndTime(),
                        null
                );
            }
            if (session.getTeacher() != null) {
                // Kiểm tra trùng lịch giảng viên
                conflictValidator.validateTeacherAvailability(
                        session.getTeacher().getId(),
                        session.getSessionDate(),
                        session.getStartTime(),
                        session.getEndTime(),
                        null
                );
            }
        }

        // 3. Xóa lịch cũ nếu có để cập nhật lịch mới
        scheduledSessionRepository.deleteByCourseClassId(classId);
        classScheduleRepository.deleteByCourseClassId(classId);

        // 4. Lưu class_schedules mới
        for (ClassSchedule schedule : schedules) {
            schedule.setCourseClass(courseClass);
        }
        classScheduleRepository.saveAll(schedules);

        // 5. Cập nhật ngày kết thúc của lớp học tự động (ngày của buổi học cuối cùng)
        LocalDate calculatedEndDate = sessions.get(sessions.size() - 1).getSessionDate();
        courseClass.setEndDate(calculatedEndDate);
        courseClassRepository.save(courseClass);

        // 6. Lưu danh sách scheduled_sessions
        return scheduledSessionRepository.saveAll(sessions);
    }
}
