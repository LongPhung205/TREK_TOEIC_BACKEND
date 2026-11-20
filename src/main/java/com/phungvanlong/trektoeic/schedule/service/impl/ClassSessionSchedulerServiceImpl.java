package com.phungvanlong.trektoeic.schedule.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassSpecification;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.service.VietnamHolidayService;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassFilterRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.PreviewScheduleRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.*;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassSessionSchedulerServiceImpl implements ClassSessionSchedulerService {

    private final CourseClassRepository courseClassRepository;
    private final ClassScheduleRepository classScheduleRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final ClassroomRepository classroomRepository;
    private final CourseRepository courseRepository;
    private final AccountRepository accountRepository;
    private final VietnamHolidayService holidayService;
    private final ScheduleConflictValidator conflictValidator;

    @Override
    public List<ScheduledSession> generatePreviewSessions(CourseClass courseClass, List<ClassSchedule> schedules,
            int totalSessions) {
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

        Account assignedTeacher = courseClass.getTeacher();
        if (assignedTeacher == null && courseClass.getTeacherId() != null) {
            assignedTeacher = accountRepository.findById(courseClass.getTeacherId()).orElse(null);
        }

        int daysScanned = 0;
        int maxScanDays = 365;

        while (sessionCount < totalSessions && daysScanned < maxScanDays) {
            int vnDayOfWeek = currentDate.getDayOfWeek().getValue() + 1;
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
                            .teacher(assignedTeacher)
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
                    String.format("Không thể xếp đủ %d buổi học trong vòng 365 ngày kể từ ngày khai giảng",
                            totalSessions));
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

        // 2. Xóa lịch cũ của chính lớp này trước để tránh tự xung đột với lịch cũ của
        // chính mình (Rollback nếu có lỗi)
        scheduledSessionRepository.deleteByCourseClassId(classId);
        classScheduleRepository.deleteByCourseClassId(classId);
        scheduledSessionRepository.flush();
        classScheduleRepository.flush();

        // 3. Chốt chặn kiểm tra xung đột phòng và giảng viên trước khi ghi nhận
        for (ScheduledSession session : sessions) {
            if (session.getClassroom() != null) {
                conflictValidator.validateRoomCapacity(session.getClassroom(), courseClass.getMaxStudents());
                conflictValidator.validateRoomAvailability(
                        session.getClassroom().getId(),
                        session.getSessionDate(),
                        session.getStartTime(),
                        session.getEndTime(),
                        null);
            }
            if (session.getTeacher() != null) {
                conflictValidator.validateTeacherAvailability(
                        session.getTeacher().getId(),
                        session.getSessionDate(),
                        session.getStartTime(),
                        session.getEndTime(),
                        null);
            }
        }

        // 4. Lưu class_schedules mới
        for (ClassSchedule schedule : schedules) {
            schedule.setCourseClass(courseClass);
        }
        classScheduleRepository.saveAll(schedules);
        classScheduleRepository.flush();

        // 5. Cập nhật ngày kết thúc của lớp học tự động
        LocalDate calculatedEndDate = sessions.get(sessions.size() - 1).getSessionDate();
        courseClass.setEndDate(calculatedEndDate);
        courseClassRepository.save(courseClass);
        courseClassRepository.flush();

        // 6. Lưu danh sách scheduled_sessions và flush ngay trong transaction để timetable cập nhật tức thì
        List<ScheduledSession> saved = scheduledSessionRepository.saveAll(sessions);
        scheduledSessionRepository.flush();
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PreviewScheduleResponse previewSchedule(PreviewScheduleRequest request) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        int totalSessions = course.getTotalSessions() != null ? course.getTotalSessions() : 24;

        CourseClass tempClass = CourseClass.builder()
                .course(course)
                .classCode("PREVIEW")
                .startDate(request.getStartDate())
                .build();

        List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(tempClass, request.getSchedules());
        List<ScheduledSession> previewSessions = generatePreviewSessions(tempClass, scheduleEntities, totalSessions);

        List<ScheduledSessionResponse> sessionResponses = previewSessions.stream()
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());

        LocalDate endDate = previewSessions.get(previewSessions.size() - 1).getSessionDate();

        // Trích xuất các ngày lễ đã né trong khoảng thời gian diễn ra khóa học
        Set<Integer> classDaysOfWeek = scheduleEntities.stream()
                .map(ClassSchedule::getDayOfWeek)
                .collect(Collectors.toSet());

        List<SkippedHolidayDto> skippedHolidays = new ArrayList<>();
        LocalDate scan = request.getStartDate();
        while (!scan.isAfter(endDate)) {
            int vnDayOfWeek = scan.getDayOfWeek().getValue() + 1;
            if (classDaysOfWeek.contains(vnDayOfWeek) && holidayService.isHoliday(scan)) {
                String holidayName = holidayService.getHolidayName(scan);
                String dayName = switch (vnDayOfWeek) {
                    case 2 -> "Thứ 2";
                    case 3 -> "Thứ 3";
                    case 4 -> "Thứ 4";
                    case 5 -> "Thứ 5";
                    case 6 -> "Thứ 6";
                    case 7 -> "Thứ 7";
                    case 8 -> "Chủ Nhật";
                    default -> "Thứ " + vnDayOfWeek;
                };
                skippedHolidays.add(SkippedHolidayDto.builder()
                        .date(scan)
                        .holidayName(holidayName)
                        .reason("Bỏ qua ca học " + dayName)
                        .build());
            }
            scan = scan.plusDays(1);
        }

        return PreviewScheduleResponse.builder()
                .totalSessions(totalSessions)
                .startDate(request.getStartDate())
                .calculatedEndDate(endDate)
                .sessions(sessionResponses)
                .skippedHolidays(skippedHolidays)
                .build();
    }

    @Override
    @Transactional
    public List<ScheduledSessionResponse> getClassSessions(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        List<ScheduledSession> sessions = scheduledSessionRepository
                .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId);

        // Self-healing: Neu lop chua co buoi hoc nao nhung co schedule_text hoac class_schedules, tu dong sinh buoi hoc
        if (sessions.isEmpty()) {
            List<ClassSchedule> existingSchedules = classScheduleRepository
                    .findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(classId);
            if (existingSchedules.isEmpty() && courseClass.getScheduleText() != null && !courseClass.getScheduleText().isBlank()) {
                Long defaultRoomId = resolveDefaultClassroomId(courseClass.getRoomOrLink());
                List<ClassScheduleItemRequest> items = parseScheduleTextToItems(courseClass.getScheduleText(), defaultRoomId);
                if (!items.isEmpty()) {
                    existingSchedules = mapScheduleItemsToEntities(courseClass, items);
                }
            }
            if (!existingSchedules.isEmpty()) {
                sessions = generateAndPersistSessions(classId, existingSchedules);
            }
        }

        return sessions.stream()
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ClassKpiStatsResponse getClassKpiStats() {
        autoTransitionStartedClasses();
        long totalClasses = courseClassRepository.countByIsDeletedFalse();
        long openClasses = courseClassRepository.countByStatusAndIsDeletedFalse(ClassStatus.OPEN);
        long inProgressClasses = courseClassRepository.countByStatusAndIsDeletedFalse(ClassStatus.IN_PROGRESS);

        List<CourseClass> classes = courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc();
        long totalStudents = classes.stream()
                .mapToLong(c -> c.getCurrentStudents() != null ? c.getCurrentStudents() : 0)
                .sum();

        return ClassKpiStatsResponse.builder()
                .totalClasses(totalClasses)
                .openClasses(openClasses)
                .inProgressClasses(inProgressClasses)
                .totalStudents(totalStudents)
                .build();
    }

    @Override
    @Transactional
    public PageResponse<ClassSummaryResponse> getClassList(ClassFilterRequest filter, Pageable pageable) {
        autoTransitionStartedClasses();
        Specification<CourseClass> spec = CourseClassSpecification.filter(filter);
        Page<CourseClass> page = courseClassRepository.findAll(spec, pageable);

        List<Long> classIds = page.getContent().stream().map(CourseClass::getId).toList();
        Map<Long, Long> completedMap = new HashMap<>();
        Map<Long, List<ClassSchedule>> schedulesMap = new HashMap<>();
        Map<Long, LocalDate> firstDateMap = new HashMap<>();

        if (!classIds.isEmpty()) {
            List<Object[]> completedRows = scheduledSessionRepository.countSessionsByClassIdsAndStatus(classIds, SessionStatus.COMPLETED);
            for (Object[] row : completedRows) {
                completedMap.put((Long) row[0], ((Number) row[1]).longValue());
            }

            List<ClassSchedule> allSchedules = classScheduleRepository.findByCourseClassIdInAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(classIds);
            for (ClassSchedule cs : allSchedules) {
                if (cs.getCourseClass() != null && cs.getCourseClass().getId() != null) {
                    schedulesMap.computeIfAbsent(cs.getCourseClass().getId(), k -> new ArrayList<>()).add(cs);
                }
            }

            List<Object[]> dateRows = scheduledSessionRepository.findFirstSessionDatesByClassIds(classIds);
            for (Object[] row : dateRows) {
                if (row[1] instanceof LocalDate ld) {
                    firstDateMap.put((Long) row[0], ld);
                } else if (row[1] instanceof java.sql.Date sd) {
                    firstDateMap.put((Long) row[0], sd.toLocalDate());
                }
            }
        }

        List<ClassSummaryResponse> content = page.getContent().stream()
                .map(c -> mapClassToSummaryResponse(
                        c,
                        completedMap.getOrDefault(c.getId(), 0L),
                        schedulesMap.getOrDefault(c.getId(), Collections.emptyList()),
                        firstDateMap.getOrDefault(c.getId(), c.getStartDate())
                ))
                .collect(Collectors.toList());

        return PageResponse.<ClassSummaryResponse>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public ClassSummaryResponse getClassSummary(Long classId) {
        autoTransitionStartedClasses();
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        return mapClassToSummaryResponse(courseClass);
    }

    @Override
    @Transactional
    public ClassSummaryResponse createClassWithSchedule(CreateClassRequest request) {
        String trimmedCode = request.getClassCode().trim().toUpperCase();
        if (courseClassRepository.existsByClassCodeAndIsDeletedFalse(trimmedCode)) {
            throw new AppException(ErrorCode.CLASS_CODE_EXISTED);
        }

        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        Account teacher = null;
        if (request.getTeacherId() != null) {
            teacher = accountRepository.findById(request.getTeacherId())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        }

        String classNameEn = (request.getClassNameEn() != null && !request.getClassNameEn().isBlank())
                ? request.getClassNameEn().trim()
                : request.getClassName().trim();

        // Xây dựng scheduleText tự động nếu có schedules
        String scheduleText = request.getScheduleText() != null ? request.getScheduleText().trim() : "";
        if (request.getSchedules() != null && !request.getSchedules().isEmpty() && scheduleText.isEmpty()) {
            scheduleText = buildScheduleText(request.getSchedules());
        }

        LocalDate endDate = request.getEndDate();
        if (endDate == null) {
            int durationWeeks = (course.getDurationWeeks() != null && course.getDurationWeeks() > 0)
                    ? course.getDurationWeeks()
                    : 12;
            endDate = request.getStartDate().plusWeeks(durationWeeks);
        }

        ClassStatus initialStatus = ClassStatus.OPEN;
        if (request.getStartDate() != null && !request.getStartDate().isAfter(LocalDate.now())) {
            initialStatus = ClassStatus.IN_PROGRESS;
        }

        CourseClass courseClass = CourseClass.builder()
                .course(course)
                .teacher(teacher)
                .teacherId(teacher != null ? teacher.getId() : null)
                .classCode(trimmedCode)
                .className(request.getClassName().trim())
                .classNameEn(classNameEn)
                .learningFormat(request.getLearningFormat())
                .scheduleText(scheduleText)
                .roomOrLink(request.getRoomOrLink())
                .startDate(request.getStartDate())
                .endDate(endDate)
                .maxStudents(request.getMaxStudents())
                .currentStudents(0)
                .status(initialStatus)
                .bannerUrl(request.getBannerUrl() != null && !request.getBannerUrl().isBlank() ? request.getBannerUrl().trim() : null)
                .build();

        CourseClass savedClass = courseClassRepository.save(courseClass);
        log.info("Mở lớp học mới thành công: code={}, course={}", savedClass.getClassCode(), course.getCourseCode());

        // Nếu có cấu hình schedules hoặc scheduleText thì tự động sinh buổi học và chốt endDate chính xác
        List<ClassScheduleItemRequest> schedules = request.getSchedules();
        if ((schedules == null || schedules.isEmpty()) && request.getScheduleText() != null && !request.getScheduleText().isBlank()) {
            Long defaultClassroomId = resolveDefaultClassroomId(request.getRoomOrLink());
            schedules = parseScheduleTextToItems(request.getScheduleText(), defaultClassroomId);
        }

        if (schedules != null && !schedules.isEmpty()) {
            List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(savedClass, schedules);
            generateAndPersistSessions(savedClass.getId(), scheduleEntities);
        }

        return getClassSummary(savedClass.getId());
    }

    @Override
    @Transactional
    public ClassSummaryResponse updateClassWithSchedule(Long classId, UpdateClassRequest request) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (request.getTeacherId() != null) {
            Account teacher = accountRepository.findById(request.getTeacherId())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
            courseClass.setTeacher(teacher);
            courseClass.setTeacherId(teacher.getId());
        }

        courseClass.setClassName(request.getClassName().trim());
        if (request.getClassNameEn() != null && !request.getClassNameEn().isBlank()) {
            courseClass.setClassNameEn(request.getClassNameEn().trim());
        }
        courseClass.setLearningFormat(request.getLearningFormat());
        if (request.getScheduleText() != null && !request.getScheduleText().isBlank()) {
            courseClass.setScheduleText(request.getScheduleText().trim());
        }
        courseClass.setRoomOrLink(request.getRoomOrLink());
        courseClass.setStartDate(request.getStartDate());
        courseClass.setMaxStudents(request.getMaxStudents());
        ClassStatus targetStatus = request.getStatus();
        if ((targetStatus == null || targetStatus == ClassStatus.OPEN || targetStatus == ClassStatus.FULL)
                && request.getStartDate() != null && !request.getStartDate().isAfter(LocalDate.now())) {
            targetStatus = ClassStatus.IN_PROGRESS;
        }
        courseClass.setStatus(targetStatus != null ? targetStatus : courseClass.getStatus());
        if (request.getBannerUrl() != null) {
            courseClass.setBannerUrl(request.getBannerUrl().trim().isEmpty() ? null : request.getBannerUrl().trim());
        }

        if (request.getEndDate() != null) {
            courseClass.setEndDate(request.getEndDate());
        }

        courseClassRepository.save(courseClass);

        // Tự động đồng bộ và sinh lại toàn bộ lịch học và ngày bế giảng chính xác né
        // ngày lễ
        if (request.getSchedules() != null && !request.getSchedules().isEmpty()) {
            courseClass.setScheduleText(buildScheduleText(request.getSchedules()));
            courseClassRepository.save(courseClass);
            List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(courseClass, request.getSchedules());
            generateAndPersistSessions(classId, scheduleEntities);
        } else {
            List<ClassSchedule> existing = classScheduleRepository
                    .findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(classId);
            if (!existing.isEmpty()) {
                List<ClassSchedule> scheduleEntities = existing.stream().map(s -> ClassSchedule.builder()
                        .courseClass(courseClass)
                        .dayOfWeek(s.getDayOfWeek())
                        .startTime(s.getStartTime())
                        .endTime(s.getEndTime())
                        .defaultClassroom(s.getDefaultClassroom())
                        .build()).collect(Collectors.toList());
                generateAndPersistSessions(classId, scheduleEntities);
            }
        }

        log.info("Cập nhật lớp học thành công: id={}, code={}", classId, courseClass.getClassCode());
        return getClassSummary(classId);
    }

    @Override
    @Transactional
    public void updateClassStatus(Long classId, ClassStatus status) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));
        courseClass.setStatus(status);
        courseClassRepository.save(courseClass);
        log.info("Cập nhật trạng thái lớp {}: {}", courseClass.getClassCode(), status);
    }

    @Override
    @Transactional
    public void deleteClass(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (courseClass.getCurrentStudents() != null && courseClass.getCurrentStudents() > 0) {
            throw new AppException(ErrorCode.CLASS_HAS_ACTIVE_STUDENTS);
        }

        courseClass.setDeleted(true);
        courseClassRepository.save(courseClass);
        log.info("Đã xóa mềm lớp học: id={}, code={}", classId, courseClass.getClassCode());
    }

    @Override
    @Transactional
    public int autoTransitionStartedClasses() {
        LocalDate today = LocalDate.now();
        int updated = courseClassRepository.autoTransitionClassesToStatus(
                today,
                List.of(ClassStatus.OPEN, ClassStatus.FULL),
                ClassStatus.IN_PROGRESS
        );
        if (updated > 0) {
            log.info("Đã tự động chuyển đổi {} lớp học đến ngày khai giảng sang trạng thái IN_PROGRESS (đang dạy)", updated);
        }
        return updated;
    }

    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 300000)
    @Transactional
    public void sweepStartedClassesScheduled() {
        autoTransitionStartedClasses();
    }

    // ===================================================================
    // HELPER MAPPERS
    // ===================================================================

    private List<ClassSchedule> mapScheduleItemsToEntities(CourseClass courseClass,
            List<ClassScheduleItemRequest> items) {
        List<ClassSchedule> list = new ArrayList<>();
        for (ClassScheduleItemRequest item : items) {
            Classroom classroom = null;
            if (item.getDefaultClassroomId() != null) {
                classroom = classroomRepository.findById(item.getDefaultClassroomId())
                        .filter(c -> !c.isDeleted())
                        .orElse(null);
            }

            ClassSchedule cs = ClassSchedule.builder()
                    .courseClass(courseClass)
                    .dayOfWeek(item.getDayOfWeek())
                    .startTime(item.getStartTime())
                    .endTime(item.getEndTime())
                    .defaultClassroom(classroom)
                    .build();
            list.add(cs);
        }
        return list;
    }

    private ScheduledSessionResponse mapSessionToResponse(ScheduledSession session) {
        String teacherName = null;
        if (session.getTeacher() != null) {
            teacherName = session.getTeacher().getUserProfile() != null
                    ? session.getTeacher().getUserProfile().getFullName()
                    : session.getTeacher().getEmail();
        }

        String originalTeacherName = null;
        if (session.getOriginalTeacher() != null) {
            originalTeacherName = session.getOriginalTeacher().getUserProfile() != null
                    ? session.getOriginalTeacher().getUserProfile().getFullName()
                    : session.getOriginalTeacher().getEmail();
        }

        return ScheduledSessionResponse.builder()
                .id(session.getId())
                .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
                .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : null)
                .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : null)
                .courseName(session.getCourseClass() != null && session.getCourseClass().getCourse() != null
                        ? session.getCourseClass().getCourse().getCourseName()
                        : null)
                .learningFormat(session.getCourseClass() != null ? session.getCourseClass().getLearningFormat() : null)
                .sessionNumber(session.getSessionNumber())
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .classroomId(session.getClassroom() != null ? session.getClassroom().getId() : null)
                .classroomCode(session.getClassroom() != null ? session.getClassroom().getCode() : null)
                .classroomCampus(session.getClassroom() != null ? session.getClassroom().getCampus() : null)
                .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
                .teacherName(teacherName)
                .isSubstitute(session.getIsSubstitute())
                .originalTeacherId(session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null)
                .originalTeacherName(originalTeacherName)
                .sessionType(session.getSessionType())
                .status(session.getStatus())
                .livekitRoomName(session.getLivekitRoomName())
                .note(session.getNote())
                .build();
    }

    private ClassSummaryResponse mapClassToSummaryResponse(CourseClass c) {
        return mapClassToSummaryResponse(c, null, null, null);
    }

    private ClassSummaryResponse mapClassToSummaryResponse(
            CourseClass c,
            Long completedSessionsOpt,
            List<ClassSchedule> schedulesOpt,
            LocalDate firstSessionDateOpt
    ) {
        int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
        int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
        int remaining = Math.max(0, max - current);
        double occupancy = max > 0 ? (double) current / max * 100.0 : 0.0;

        String teacherName = null;
        if (c.getTeacher() != null) {
            teacherName = c.getTeacher().getUserProfile() != null
                    ? c.getTeacher().getUserProfile().getFullName()
                    : c.getTeacher().getEmail();
        }

        long completedSessions = completedSessionsOpt != null
                ? completedSessionsOpt
                : scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(c.getId(), SessionStatus.COMPLETED);

        int totalSessions = (c.getCourse() != null && c.getCourse().getTotalSessions() != null)
                ? c.getCourse().getTotalSessions()
                : 24;

        List<ClassSchedule> schedules = schedulesOpt != null
                ? schedulesOpt
                : classScheduleRepository.findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(c.getId());

        List<ClassScheduleResponse> scheduleResponses = schedules.stream()
                .map(s -> ClassScheduleResponse.builder()
                        .id(s.getId())
                        .dayOfWeek(s.getDayOfWeek())
                        .startTime(s.getStartTime())
                        .endTime(s.getEndTime())
                        .classroomId(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getId() : null)
                        .classroomCode(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getCode() : null)
                        .classroomCampus(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getCampus() : null)
                        .build())
                .collect(Collectors.toList());

        // Nếu lớp học chưa có bản ghi trong class_schedules nhưng có schedule_text, tự động trích xuất
        if (scheduleResponses.isEmpty() && c.getScheduleText() != null && !c.getScheduleText().isBlank()) {
            scheduleResponses = parseScheduleTextToResponses(c.getScheduleText());
        }

        LocalDate firstSessionDate = firstSessionDateOpt != null
                ? firstSessionDateOpt
                : scheduledSessionRepository
                        .findFirstByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(c.getId())
                        .map(ScheduledSession::getSessionDate)
                        .orElse(c.getStartDate());

        return ClassSummaryResponse.builder()
                .id(c.getId())
                .courseId(c.getCourse() != null ? c.getCourse().getId() : null)
                .courseCode(c.getCourse() != null ? c.getCourse().getCourseCode() : null)
                .courseName(c.getCourse() != null ? c.getCourse().getCourseName() : null)
                .courseNameEn(c.getCourse() != null ? c.getCourse().getCourseNameEn() : null)
                .classCode(c.getClassCode())
                .className(c.getClassName())
                .classNameEn(c.getClassNameEn())
                .learningFormat(c.getLearningFormat())
                .scheduleText(c.getScheduleText())
                .roomOrLink(c.getRoomOrLink())
                .bannerUrl(c.getBannerUrl() != null && !c.getBannerUrl().isBlank() ? c.getBannerUrl() : (c.getCourse() != null ? c.getCourse().getBannerUrl() : null))
                .startDate(c.getStartDate())
                .firstSessionDate(firstSessionDate)
                .endDate(c.getEndDate())
                .maxStudents(max)
                .currentStudents(current)
                .remainingSeats(remaining)
                .occupancyRate(Math.round(occupancy * 10.0) / 10.0)
                .status(c.getStatus())
                .teacherId(c.getTeacherId())
                .teacherName(teacherName)
                .completedSessions((int) completedSessions)
                .totalSessions(totalSessions)
                .schedules(scheduleResponses)
                .build();
    }

    private String buildScheduleText(List<ClassScheduleItemRequest> items) {
        StringBuilder sb = new StringBuilder();
        List<String> days = new ArrayList<>();
        for (ClassScheduleItemRequest item : items) {
            String dayStr = switch (item.getDayOfWeek()) {
                case 2 -> "T2";
                case 3 -> "T3";
                case 4 -> "T4";
                case 5 -> "T5";
                case 6 -> "T6";
                case 7 -> "T7";
                case 8 -> "CN";
                default -> "T" + item.getDayOfWeek();
            };
            days.add(dayStr);
        }
        sb.append(String.join("-", days));
        if (!items.isEmpty()) {
            sb.append(" (").append(items.get(0).getStartTime()).append(" - ").append(items.get(0).getEndTime())
                    .append(")");
        }
        return sb.toString();
    }

    private List<ClassScheduleResponse> parseScheduleTextToResponses(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        LocalTime startTime = LocalTime.of(18, 0);
        LocalTime endTime = LocalTime.of(20, 0);
        java.util.regex.Matcher timeMatcher = java.util.regex.Pattern
                .compile("(\\d{1,2}:\\d{2})\\s*[-–]\\s*(\\d{1,2}:\\d{2})").matcher(text);
        if (timeMatcher.find()) {
            String s1 = timeMatcher.group(1).length() == 4 ? "0" + timeMatcher.group(1) : timeMatcher.group(1);
            String s2 = timeMatcher.group(2).length() == 4 ? "0" + timeMatcher.group(2) : timeMatcher.group(2);
            startTime = LocalTime.parse(s1);
            endTime = LocalTime.parse(s2);
        }

        String dayPart = text.contains("(") ? text.substring(0, text.indexOf('(')) : text;
        List<Integer> days = new ArrayList<>();

        if (java.util.regex.Pattern.compile("chủ nhật|cn", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(dayPart)
                .find()) {
            days.add(8);
        }

        java.util.regex.Matcher dayMatcher = java.util.regex.Pattern.compile("[2-7]").matcher(dayPart);
        while (dayMatcher.find()) {
            int d = Integer.parseInt(dayMatcher.group());
            if (!days.contains(d)) {
                days.add(d);
            }
        }

        Collections.sort(days);

        final LocalTime finalStart = startTime;
        final LocalTime finalEnd = endTime;
        return days.stream()
                .map(d -> ClassScheduleResponse.builder()
                        .dayOfWeek(d)
                        .startTime(finalStart)
                        .endTime(finalEnd)
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public Long resolveDefaultClassroomId(String roomOrLink) {
        if (roomOrLink != null && !roomOrLink.isBlank()) {
            String trimmed = roomOrLink.trim();
            Optional<Classroom> exact = classroomRepository.findByCodeAndIsDeletedFalse(trimmed);
            if (exact.isPresent()) {
                return exact.get().getId();
            }
            List<Classroom> allRooms = classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc();
            for (Classroom room : allRooms) {
                if (trimmed.toLowerCase().contains(room.getCode().toLowerCase())
                        || room.getCode().toLowerCase().contains(trimmed.toLowerCase())) {
                    return room.getId();
                }
            }
        }
        return classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc().stream()
                .filter(r -> r.getStatus() == ClassroomStatus.AVAILABLE)
                .map(Classroom::getId)
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<ClassScheduleItemRequest> parseScheduleTextToItems(String text, Long defaultClassroomId) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        LocalTime startTime = LocalTime.of(18, 0);
        LocalTime endTime = LocalTime.of(20, 0);
        java.util.regex.Matcher timeMatcher = java.util.regex.Pattern
                .compile("(\\d{1,2}:\\d{2})\\s*[-–]\\s*(\\d{1,2}:\\d{2})").matcher(text);
        if (timeMatcher.find()) {
            String s1 = timeMatcher.group(1).length() == 4 ? "0" + timeMatcher.group(1) : timeMatcher.group(1);
            String s2 = timeMatcher.group(2).length() == 4 ? "0" + timeMatcher.group(2) : timeMatcher.group(2);
            startTime = LocalTime.parse(s1);
            endTime = LocalTime.parse(s2);
        }

        String dayPart = text.contains("(") ? text.substring(0, text.indexOf('(')) : text;
        List<Integer> days = new ArrayList<>();

        if (java.util.regex.Pattern.compile("chủ nhật|cn", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(dayPart)
                .find()) {
            days.add(8);
        }

        java.util.regex.Matcher dayMatcher = java.util.regex.Pattern.compile("[2-7]").matcher(dayPart);
        while (dayMatcher.find()) {
            int d = Integer.parseInt(dayMatcher.group());
            if (!days.contains(d)) {
                days.add(d);
            }
        }

        if (days.isEmpty()) {
            days.addAll(List.of(2, 4, 6));
        }

        Collections.sort(days);

        final LocalTime finalStart = startTime;
        final LocalTime finalEnd = endTime;
        return days.stream()
                .map(d -> ClassScheduleItemRequest.builder()
                        .dayOfWeek(d)
                        .startTime(finalStart)
                        .endTime(finalEnd)
                        .defaultClassroomId(defaultClassroomId)
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<ScheduledSession> generateSessionsForClass(Long classId, List<ClassScheduleItemRequest> scheduleItems) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(courseClass, scheduleItems);
        return generateAndPersistSessions(classId, scheduleEntities);
    }
}
