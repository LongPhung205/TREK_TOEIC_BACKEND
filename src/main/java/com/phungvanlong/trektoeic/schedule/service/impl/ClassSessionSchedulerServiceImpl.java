package com.phungvanlong.trektoeic.schedule.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassSpecification;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.service.VietnamHolidayService;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassFilterRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.PreviewScheduleRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.*;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ClassScheduleRepository;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.sql.Date;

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
    private final ClassRegistrationWindow registrationWindow;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleConflictValidator conflictValidator;

    private ClassSessionSchedulerService self;

    @Autowired
    public void setSelf(@Lazy ClassSessionSchedulerService self) {
        this.self = self;
    }

    private ClassSessionSchedulerService getSelf() {
        return self != null ? self : this;
    }

    @Override
    public List<ScheduledSession> generatePreviewSessions(CourseClass courseClass, List<ClassSchedule> schedules,
            int totalSessions) {
        if (courseClass == null || schedules == null || schedules.isEmpty() || totalSessions <= 0) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Thông tin lớp học hoặc cấu hình lịch không hợp lệ");
        }

        Map<Integer, List<ClassSchedule>> schedulesByDayOfWeek = groupSchedulesByDayOfWeek(schedules);
        List<ScheduledSession> generatedSessions = new ArrayList<>();
        LocalDate currentDate = courseClass.getStartDate();
        Account assignedTeacher = resolveAssignedTeacher(courseClass);

        int sessionCount = 0;
        int daysScanned = 0;
        int maxScanDays = 365;

        while (sessionCount < totalSessions && daysScanned < maxScanDays) {
            int vnDayOfWeek = currentDate.getDayOfWeek().getValue() + 1;
            boolean isHoliday = holidayService.isHoliday(currentDate);

            if (!isHoliday && schedulesByDayOfWeek.containsKey(vnDayOfWeek)) {
                List<ClassSchedule> daySchedules = schedulesByDayOfWeek.get(vnDayOfWeek);
                sessionCount = generateSessionsForDay(
                        currentDate, daySchedules, sessionCount, totalSessions, courseClass, assignedTeacher, generatedSessions);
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

    private Map<Integer, List<ClassSchedule>> groupSchedulesByDayOfWeek(List<ClassSchedule> schedules) {
        List<ClassSchedule> sortedSchedules = new ArrayList<>(schedules);
        sortedSchedules.sort(Comparator.comparingInt(ClassSchedule::getDayOfWeek)
                .thenComparing(ClassSchedule::getStartTime));

        Map<Integer, List<ClassSchedule>> map = new HashMap<>();
        for (ClassSchedule schedule : sortedSchedules) {
            map.computeIfAbsent(schedule.getDayOfWeek(), k -> new ArrayList<>()).add(schedule);
        }
        return map;
    }

    private Account resolveAssignedTeacher(CourseClass courseClass) {
        Account assignedTeacher = courseClass.getTeacher();
        if (assignedTeacher == null && courseClass.getTeacherId() != null) {
            assignedTeacher = accountRepository.findById(courseClass.getTeacherId()).orElse(null);
        }
        return assignedTeacher;
    }

    private int generateSessionsForDay(
            LocalDate currentDate,
            List<ClassSchedule> daySchedules,
            int currentSessionCount,
            int totalSessions,
            CourseClass courseClass,
            Account assignedTeacher,
            List<ScheduledSession> generatedSessions
    ) {
        int count = currentSessionCount;
        for (ClassSchedule schedule : daySchedules) {
            if (count >= totalSessions) {
                break;
            }
            count++;
            ScheduledSession session = ScheduledSession.builder()
                    .courseClass(courseClass)
                    .sessionNumber(count)
                    .sessionDate(currentDate)
                    .startTime(schedule.getStartTime())
                    .endTime(schedule.getEndTime())
                    .classroom(schedule.getDefaultClassroom())
                    .teacher(assignedTeacher)
                    .isSubstitute(false)
                    .originalTeacher(null)
                    .sessionType(SessionType.REGULAR)
                    .status(SessionStatus.SCHEDULED)
                    .livekitRoomName(courseClass.getClassCode() + "-SESSION-" + count)
                    .build();

            generatedSessions.add(session);
        }
        return count;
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
                sessions = getSelf().generateAndPersistSessions(classId, existingSchedules);
            }
        }

        return sessions.stream()
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ClassKpiStatsResponse getClassKpiStats() {
        getSelf().autoTransitionStartedClasses();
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
        getSelf().autoTransitionStartedClasses();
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
                } else if (row[1] instanceof Date sd) {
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
        getSelf().autoTransitionStartedClasses();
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

        List<ClassScheduleItemRequest> schedules = resolveCreateClassSchedules(request);
        validateCreateClassRooms(request, schedules);

        Account teacher = resolveTeacher(request.getTeacherId());
        String classNameEn = (request.getClassNameEn() != null && !request.getClassNameEn().isBlank())
                ? request.getClassNameEn().trim()
                : request.getClassName().trim();

        String scheduleText = resolveInitialScheduleText(request);
        LocalDate endDate = calculateEndDate(request.getStartDate(), request.getEndDate(), course);
        ClassStatus initialStatus = determineInitialStatus(request.getStartDate());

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

        if (schedules != null && !schedules.isEmpty()) {
            List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(savedClass, schedules);
            getSelf().generateAndPersistSessions(savedClass.getId(), scheduleEntities);
        }

        return getSelf().getClassSummary(savedClass.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public String getNextClassCode(Long courseId) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        String prefix = course.getCourseCode().trim().toUpperCase() + "-K";
        Pattern pattern = Pattern.compile("^" + Pattern.quote(prefix) + "(\\d+)$", Pattern.CASE_INSENSITIVE);
        int maxSequence = courseClassRepository.findByCourseIdOrderByStartDateAsc(courseId).stream()
                .map(CourseClass::getClassCode)
                .filter(Objects::nonNull)
                .map(pattern::matcher)
                .filter(Matcher::matches)
                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                .max()
                .orElse(0);

        int sequence = maxSequence + 1;
        String candidate;
        do {
            candidate = prefix + String.format("%02d", sequence++);
        } while (courseClassRepository.existsByClassCode(candidate));
        return candidate;
    }

    private void validateCreateClassRooms(CreateClassRequest request, List<ClassScheduleItemRequest> schedules) {
        if (request.getLearningFormat() == LearningFormat.ONLINE) {
            return;
        }
        if (schedules == null || schedules.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Lớp học trực tiếp cần ít nhất một ca và phòng học");
        }

        String selectedCampus = null;
        for (ClassScheduleItemRequest schedule : schedules) {
            if (schedule.getDefaultClassroomId() == null) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Vui lòng chọn phòng cho tất cả ca học trực tiếp");
            }
            Classroom room = classroomRepository.findById(schedule.getDefaultClassroomId())
                    .filter(classroom -> !classroom.isDeleted() && classroom.getStatus() == ClassroomStatus.AVAILABLE)
                    .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_FAILED, "Phòng học không tồn tại hoặc không khả dụng"));
            if (room.getRoomType() != RoomType.OFFLINE) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Vui lòng chọn phòng trực tiếp");
            }
            if (room.getCapacity() == null || room.getCapacity() < request.getMaxStudents()) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Sức chứa phòng học nhỏ hơn sĩ số tối đa của lớp");
            }
            if (selectedCampus == null) {
                selectedCampus = room.getCampus();
            } else if (!selectedCampus.equals(room.getCampus())) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Các ca học của lớp phải cùng một cơ sở");
            }
        }
    }

    private Account resolveTeacher(Long teacherId) {
        if (teacherId == null) {
            return null;
        }
        return accountRepository.findById(teacherId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private String resolveInitialScheduleText(CreateClassRequest request) {
        String scheduleText = request.getScheduleText() != null ? request.getScheduleText().trim() : "";
        if (request.getSchedules() != null && !request.getSchedules().isEmpty() && scheduleText.isEmpty()) {
            return buildScheduleText(request.getSchedules());
        }
        return scheduleText;
    }

    private LocalDate calculateEndDate(LocalDate startDate, LocalDate requestedEndDate, Course course) {
        if (requestedEndDate != null) {
            return requestedEndDate;
        }
        int durationWeeks = (course.getDurationWeeks() != null && course.getDurationWeeks() > 0)
                ? course.getDurationWeeks()
                : 12;
        return startDate.plusWeeks(durationWeeks);
    }

    private ClassStatus determineInitialStatus(LocalDate startDate) {
        if (startDate != null && !startDate.isAfter(LocalDate.now())) {
            return ClassStatus.IN_PROGRESS;
        }
        return ClassStatus.OPEN;
    }

    private List<ClassScheduleItemRequest> resolveCreateClassSchedules(CreateClassRequest request) {
        List<ClassScheduleItemRequest> schedules = request.getSchedules();
        if ((schedules == null || schedules.isEmpty()) && request.getScheduleText() != null && !request.getScheduleText().isBlank()) {
            Long defaultClassroomId = resolveDefaultClassroomId(request.getRoomOrLink());
            return parseScheduleTextToItems(request.getScheduleText(), defaultClassroomId);
        }
        return schedules;
    }

    @Override
    @Transactional
    public ClassSummaryResponse updateClassWithSchedule(Long classId, UpdateClassRequest request) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        updateClassFields(courseClass, request);
        courseClassRepository.save(courseClass);

        syncUpdatedClassSchedules(classId, courseClass, request.getSchedules());

        log.info("Cập nhật lớp học thành công: id={}, code={}", classId, courseClass.getClassCode());
        return getSelf().getClassSummary(classId);
    }

    private void updateClassFields(CourseClass courseClass, UpdateClassRequest request) {
        LocalDate previousStartDate = courseClass.getStartDate();
        ClassStatus previousStatus = courseClass.getStatus();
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
        boolean startDateChanged = !Objects.equals(previousStartDate, request.getStartDate());
        if (previousStatus == ClassStatus.CLOSED || targetStatus == ClassStatus.CLOSED) {
            targetStatus = ClassStatus.CLOSED;
        } else if (startDateChanged) {
            LocalDate newStartDate = request.getStartDate();
            if (newStartDate != null && !newStartDate.isAfter(registrationWindow.currentTime().toLocalDate())) {
                targetStatus = ClassStatus.IN_PROGRESS;
            } else if (newStartDate != null) {
                int currentStudents = courseClass.getCurrentStudents() == null ? 0 : courseClass.getCurrentStudents();
                int maxStudents = request.getMaxStudents();
                targetStatus = currentStudents >= maxStudents
                        ? ClassStatus.FULL
                        : registrationWindow.isClosed(newStartDate)
                                ? ClassStatus.REGISTRATION_CLOSED
                                : ClassStatus.OPEN;
            }
        } else if ((targetStatus == null || targetStatus == ClassStatus.OPEN || targetStatus == ClassStatus.FULL)
                && request.getStartDate() != null && !request.getStartDate().isAfter(registrationWindow.currentTime().toLocalDate())) {
            targetStatus = ClassStatus.IN_PROGRESS;
        }
        courseClass.setStatus(targetStatus != null ? targetStatus : courseClass.getStatus());
        if (request.getBannerUrl() != null) {
            courseClass.setBannerUrl(request.getBannerUrl().trim().isEmpty() ? null : request.getBannerUrl().trim());
        }

        if (request.getEndDate() != null) {
            courseClass.setEndDate(request.getEndDate());
        }
    }

    private void syncUpdatedClassSchedules(Long classId, CourseClass courseClass, List<ClassScheduleItemRequest> schedules) {
        if (schedules != null && !schedules.isEmpty()) {
            courseClass.setScheduleText(buildScheduleText(schedules));
            courseClassRepository.save(courseClass);
            List<ClassSchedule> scheduleEntities = mapScheduleItemsToEntities(courseClass, schedules);
            getSelf().generateAndPersistSessions(classId, scheduleEntities);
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
                getSelf().generateAndPersistSessions(classId, scheduleEntities);
            }
        }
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
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        int updated = courseClassRepository.autoTransitionClassesToStatus(
                today,
                List.of(ClassStatus.OPEN, ClassStatus.FULL, ClassStatus.REGISTRATION_CLOSED),
                ClassStatus.IN_PROGRESS
        );
        if (updated > 0) {
            log.info("Đã tự động chuyển đổi {} lớp học đến ngày khai giảng sang trạng thái IN_PROGRESS (đang dạy)", updated);
        }
        return updated;
    }

    @Scheduled(fixedRate = 300000)
    @Transactional
    public void sweepStartedClassesScheduled() {
        getSelf().autoTransitionStartedClasses();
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
        return scheduleMapper.toSessionResponse(session);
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

        String teacherName = resolveTeacherName(c.getTeacher());
        long completedSessions = resolveCompletedSessions(c.getId(), completedSessionsOpt);
        int totalSessions = resolveTotalSessions(c.getCourse());
        List<ClassScheduleResponse> scheduleResponses = resolveScheduleResponses(c, schedulesOpt);
        LocalDate firstSessionDate = resolveFirstSessionDate(c, firstSessionDateOpt);
        String bannerUrl = resolveBannerUrl(c);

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
                .bannerUrl(bannerUrl)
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

    private String resolveTeacherName(Account teacher) {
        if (teacher == null) {
            return null;
        }
        return teacher.getUserProfile() != null
                ? teacher.getUserProfile().getFullName()
                : teacher.getEmail();
    }

    private long resolveCompletedSessions(Long classId, Long completedSessionsOpt) {
        return completedSessionsOpt != null
                ? completedSessionsOpt
                : scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(classId, SessionStatus.COMPLETED);
    }

    private int resolveTotalSessions(Course course) {
        return (course != null && course.getTotalSessions() != null)
                ? course.getTotalSessions()
                : 24;
    }

    private List<ClassScheduleResponse> resolveScheduleResponses(CourseClass c, List<ClassSchedule> schedulesOpt) {
        List<ClassSchedule> schedules = schedulesOpt != null
                ? schedulesOpt
                : classScheduleRepository.findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(c.getId());

        List<ClassScheduleResponse> scheduleResponses = schedules.stream()
                .map(this::mapScheduleToResponse)
                .collect(Collectors.toList());

        if (scheduleResponses.isEmpty() && c.getScheduleText() != null && !c.getScheduleText().isBlank()) {
            scheduleResponses = parseScheduleTextToResponses(c.getScheduleText());
        }
        return scheduleResponses;
    }

    private ClassScheduleResponse mapScheduleToResponse(ClassSchedule s) {
        return ClassScheduleResponse.builder()
                .id(s.getId())
                .dayOfWeek(s.getDayOfWeek())
                .startTime(s.getStartTime())
                .endTime(s.getEndTime())
                .classroomId(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getId() : null)
                .classroomCode(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getCode() : null)
                .classroomCampus(s.getDefaultClassroom() != null ? s.getDefaultClassroom().getCampus() : null)
                .build();
    }

    private LocalDate resolveFirstSessionDate(CourseClass c, LocalDate firstSessionDateOpt) {
        return firstSessionDateOpt != null
                ? firstSessionDateOpt
                : scheduledSessionRepository
                        .findFirstByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(c.getId())
                        .map(ScheduledSession::getSessionDate)
                        .orElse(c.getStartDate());
    }

    private String resolveBannerUrl(CourseClass c) {
        if (c.getBannerUrl() != null && !c.getBannerUrl().isBlank()) {
            return c.getBannerUrl();
        }
        return c.getCourse() != null ? c.getCourse().getBannerUrl() : null;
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
        Matcher timeMatcher = Pattern
                .compile("(\\d{1,2}:\\d{2})\\s*[-–]\\s*(\\d{1,2}:\\d{2})").matcher(text);
        if (timeMatcher.find()) {
            String s1 = timeMatcher.group(1).length() == 4 ? "0" + timeMatcher.group(1) : timeMatcher.group(1);
            String s2 = timeMatcher.group(2).length() == 4 ? "0" + timeMatcher.group(2) : timeMatcher.group(2);
            startTime = LocalTime.parse(s1);
            endTime = LocalTime.parse(s2);
        }

        String dayPart = text.contains("(") ? text.substring(0, text.indexOf('(')) : text;
        List<Integer> days = new ArrayList<>();

        if (Pattern.compile("chủ nhật|cn", Pattern.CASE_INSENSITIVE).matcher(dayPart)
                .find()) {
            days.add(8);
        }

        Matcher dayMatcher = Pattern.compile("[2-7]").matcher(dayPart);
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
        Matcher timeMatcher = Pattern
                .compile("(\\d{1,2}:\\d{2})\\s*[-–]\\s*(\\d{1,2}:\\d{2})").matcher(text);
        if (timeMatcher.find()) {
            String s1 = timeMatcher.group(1).length() == 4 ? "0" + timeMatcher.group(1) : timeMatcher.group(1);
            String s2 = timeMatcher.group(2).length() == 4 ? "0" + timeMatcher.group(2) : timeMatcher.group(2);
            startTime = LocalTime.parse(s1);
            endTime = LocalTime.parse(s2);
        }

        String dayPart = text.contains("(") ? text.substring(0, text.indexOf('(')) : text;
        List<Integer> days = new ArrayList<>();

        if (Pattern.compile("chủ nhật|cn", Pattern.CASE_INSENSITIVE).matcher(dayPart)
                .find()) {
            days.add(8);
        }

        Matcher dayMatcher = Pattern.compile("[2-7]").matcher(dayPart);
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
        return getSelf().generateAndPersistSessions(classId, scheduleEntities);
    }
}
