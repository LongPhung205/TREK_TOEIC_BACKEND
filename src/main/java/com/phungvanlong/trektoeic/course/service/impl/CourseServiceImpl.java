package com.phungvanlong.trektoeic.course.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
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
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;
import com.phungvanlong.trektoeic.course.mapper.CourseMapper;
import com.phungvanlong.trektoeic.course.repository.CourseCategoryRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.repository.CourseSpecification;
import com.phungvanlong.trektoeic.course.service.CourseService;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service implementation for Course catalog and Scheduled Classes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CourseServiceImpl implements CourseService {
    private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final CourseRepository courseRepository;
    private final CourseCategoryRepository courseCategoryRepository;
    private final CourseClassRepository courseClassRepository;
    private final CourseMapper courseMapper;
    private final AccountRepository accountRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final ClassSessionSchedulerService schedulerService;

    @Override
    public List<CourseCategoryResponse> getAllCategories() {
        List<CourseCategory> categories = courseCategoryRepository.findAllByIsDeletedFalse();
        return categories.stream()
                .map(courseMapper::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PageResponse<CourseSummaryResponse> getCourses(CourseFilterRequest filter) {
        int page = filter != null && filter.getPage() >= 0 ? filter.getPage() : 0;
        int size = filter != null && filter.getSize() > 0 ? filter.getSize() : 15;
        String sortBy = filter != null && filter.getSortBy() != null ? filter.getSortBy() : "createdAt";
        Sort.Direction direction = filter != null && "ASC".equalsIgnoreCase(filter.getSortDir()) 
                ? Sort.Direction.ASC : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Specification<Course> spec = CourseSpecification.filter(filter);

        Page<Course> coursePage = courseRepository.findAll(spec, pageable);

        // Batch fetch open class count and classes for all courses on the current page in single queries (fixes N+1 problem)
        List<Long> courseIds = coursePage.getContent().stream().map(Course::getId).toList();
        Map<Long, Integer> openClassCountMap = new HashMap<>();
        Map<Long, List<CourseClassResponse>> courseClassesMap = new HashMap<>();
        if (!courseIds.isEmpty()) {
            List<Object[]> counts = filter != null && filter.isUpcomingOnly()
                    ? courseClassRepository.countUpcomingOpenClassesByCourseIds(
                            courseIds, ClassStatus.OPEN, LocalDate.now(BUSINESS_TIME_ZONE))
                    : courseClassRepository.countOpenClassesByCourseIds(courseIds, ClassStatus.OPEN);
            for (Object[] row : counts) {
                Long cId = (Long) row[0];
                Number count = (Number) row[1];
                openClassCountMap.put(cId, count.intValue());
            }

            List<CourseClass> classes = courseClassRepository.findByCourseIdInAndIsDeletedFalseOrderByStartDateAsc(courseIds);
            for (CourseClass cc : classes) {
                if (filter != null && filter.isUpcomingOnly()
                        && (cc.getStartDate() == null
                                || !cc.getStartDate().isAfter(LocalDate.now(BUSINESS_TIME_ZONE))
                                || cc.getStatus() == ClassStatus.IN_PROGRESS
                                || (filter.getLearningFormat() != null
                                        && cc.getLearningFormat() != filter.getLearningFormat()))) {
                    continue;
                }
                if (cc.getCourse() != null && cc.getCourse().getId() != null) {
                    courseClassesMap.computeIfAbsent(cc.getCourse().getId(), k -> new ArrayList<>())
                            .add(courseMapper.toClassResponse(cc));
                }
            }
        }

        List<CourseSummaryResponse> content = coursePage.getContent().stream()
                .map(course -> courseMapper.toSummaryResponse(
                        course,
                        openClassCountMap.getOrDefault(course.getId(), 0),
                        courseClassesMap.getOrDefault(course.getId(), Collections.emptyList())
                ))
                .collect(Collectors.toList());

        return PageResponse.<CourseSummaryResponse>builder()
                .content(content)
                .pageNumber(coursePage.getNumber())
                .pageSize(coursePage.getSize())
                .totalElements(coursePage.getTotalElements())
                .totalPages(coursePage.getTotalPages())
                .isLast(coursePage.isLast())
                .build();
    }

    @Override
    public CourseDetailResponse getCourseDetail(Long id) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        List<CourseClass> classes = courseClassRepository
                .findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(course.getId());

        return courseMapper.toDetailResponse(course, classes);
    }

    @Override
    public List<CourseClassResponse> getCourseClasses(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new AppException(ErrorCode.COURSE_NOT_FOUND);
        }
        List<CourseClass> classes = courseClassRepository
                .findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(courseId);

        return classes.stream()
                .map(courseMapper::toClassResponse)
                .collect(Collectors.toList());
    }

    @Override
    public CourseClassResponse getClassDetail(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        return courseMapper.toClassResponse(courseClass);
    }

    @Override
    @Transactional
    public CourseDetailResponse createCourse(CreateCourseRequest request) {
        String courseCode = request.getCourseCode().trim().toUpperCase();
        if (courseRepository.existsByCourseCodeAndIsDeletedFalse(courseCode)) {
            throw new AppException(ErrorCode.COURSE_CODE_EXISTED);
        }

        CourseCategory category = courseCategoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

        String courseNameEn = (request.getCourseNameEn() != null && !request.getCourseNameEn().isBlank())
                ? request.getCourseNameEn().trim()
                : request.getCourseName().trim();

        Course course = Course.builder()
                .courseCode(courseCode)
                .courseName(request.getCourseName().trim())
                .courseNameEn(courseNameEn)
                .category(category)
                .targetScore(request.getTargetScore())
                .durationWeeks(request.getDurationWeeks())
                .totalSessions(request.getTotalSessions())
                .originalFee(request.getOriginalFee())
                .discountedFee(request.getDiscountedFee())
                .bannerUrl(request.getBannerUrl())
                .syllabus(request.getSyllabus())
                .status(CourseStatus.ACTIVE)
                .build();

        Course savedCourse = courseRepository.save(course);
        log.info("Created new course: {} - {}", savedCourse.getCourseCode(), savedCourse.getCourseName());
        return courseMapper.toDetailResponse(savedCourse, new ArrayList<>());
    }

    @Override
    @Transactional
    public CourseClassResponse createClass(Long courseId, CreateClassRequest request) {
        Long targetCourseId = courseId != null ? courseId : request.getCourseId();
        Course course = courseRepository.findByIdAndIsDeletedFalse(targetCourseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        String classCode = request.getClassCode().trim().toUpperCase();
        if (courseClassRepository.existsByClassCodeAndIsDeletedFalse(classCode)) {
            throw new AppException(ErrorCode.CLASS_CODE_EXISTED);
        }

        String classNameEn = (request.getClassNameEn() != null && !request.getClassNameEn().isBlank())
                ? request.getClassNameEn().trim()
                : request.getClassName().trim();

        LocalDate endDate = request.getEndDate();
        if (endDate == null) {
            int durationWeeks = (course.getDurationWeeks() != null && course.getDurationWeeks() > 0)
                    ? course.getDurationWeeks() : 12;
            endDate = request.getStartDate().plusWeeks(durationWeeks);
        }

        String scheduleText = request.getScheduleText() != null ? request.getScheduleText().trim() : "";

        Account teacher = null;
        if (request.getTeacherId() != null) {
            teacher = accountRepository.findById(request.getTeacherId()).orElse(null);
        }

        CourseClass courseClass = CourseClass.builder()
                .course(course)
                .teacher(teacher)
                .teacherId(teacher != null ? teacher.getId() : null)
                .classCode(classCode)
                .className(request.getClassName().trim())
                .classNameEn(classNameEn)
                .learningFormat(request.getLearningFormat())
                .scheduleText(scheduleText)
                .roomOrLink(request.getRoomOrLink())
                .startDate(request.getStartDate())
                .endDate(endDate)
                .maxStudents(request.getMaxStudents())
                .currentStudents(0)
                .status(request.getStartDate() != null && !request.getStartDate().isAfter(LocalDate.now()) ? ClassStatus.IN_PROGRESS : ClassStatus.OPEN)
                .bannerUrl(request.getBannerUrl() != null && !request.getBannerUrl().isBlank() ? request.getBannerUrl().trim() : null)
                .build();

        CourseClass savedClass = courseClassRepository.save(courseClass);
        courseClassRepository.flush();
        log.info("Scheduled new class: {} for course: {}", savedClass.getClassCode(), course.getCourseCode());

        // Tu dong sinh class_schedules va scheduled_sessions de cap nhat vao Timetable
        List<ClassScheduleItemRequest> schedules = request.getSchedules();
        if ((schedules == null || schedules.isEmpty()) && request.getScheduleText() != null && !request.getScheduleText().isBlank()) {
            Long defaultClassroomId = schedulerService.resolveDefaultClassroomId(request.getRoomOrLink());
            schedules = schedulerService.parseScheduleTextToItems(request.getScheduleText(), defaultClassroomId);
        }

        LocalDate firstSessionDate = savedClass.getStartDate();
        if (schedules != null && !schedules.isEmpty()) {
            List<ScheduledSession> sessions = schedulerService.generateSessionsForClass(savedClass.getId(), schedules);
            if (!sessions.isEmpty()) {
                firstSessionDate = sessions.get(0).getSessionDate();
            }
        }

        CourseClassResponse response = courseMapper.toClassResponse(savedClass);
        response.setFirstSessionDate(firstSessionDate);
        return response;
    }

    @Override
    @Transactional
    public CourseDetailResponse updateCourse(Long courseId, UpdateCourseRequest request) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        CourseCategory category = courseCategoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

        course.setCourseName(request.getCourseName().trim());
        if (request.getCourseNameEn() != null && !request.getCourseNameEn().isBlank()) {
            course.setCourseNameEn(request.getCourseNameEn().trim());
        }
        course.setCategory(category);
        course.setTargetScore(request.getTargetScore());
        course.setDurationWeeks(request.getDurationWeeks());
        course.setTotalSessions(request.getTotalSessions());
        course.setOriginalFee(request.getOriginalFee());
        course.setDiscountedFee(request.getDiscountedFee());
        course.setBannerUrl(request.getBannerUrl());
        course.setSyllabus(request.getSyllabus());
        if (request.getStatus() != null) {
            course.setStatus(request.getStatus());
        }

        Course updatedCourse = courseRepository.save(course);
        log.info("Updated course {}: {}", updatedCourse.getCourseCode(), updatedCourse.getCourseName());

        List<CourseClass> classes = courseClassRepository
                .findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(courseId);
        return courseMapper.toDetailResponse(updatedCourse, classes);
    }

    @Override
    @Transactional
    public void deleteCourse(Long courseId) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        List<CourseClass> classes = courseClassRepository
                .findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(courseId);

        boolean hasActiveStudents = classes.stream()
                .anyMatch(c -> c.getCurrentStudents() != null && c.getCurrentStudents() > 0);
        if (hasActiveStudents) {
            throw new AppException(ErrorCode.COURSE_HAS_ACTIVE_STUDENTS);
        }

        course.setDeleted(true);
        course.setStatus(CourseStatus.INACTIVE);
        for (CourseClass c : classes) {
            c.setDeleted(true);
            c.setStatus(ClassStatus.CLOSED);
        }

        courseRepository.save(course);
        courseClassRepository.saveAll(classes);
        log.info("Soft-deleted course {}: {}", course.getCourseCode(), course.getCourseName());
    }

    @Override
    @Transactional
    public CourseClassResponse updateClass(Long classId, UpdateClassRequest request) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        int current = courseClass.getCurrentStudents() != null ? courseClass.getCurrentStudents() : 0;
        if (request.getMaxStudents() < current) {
            throw new AppException(ErrorCode.INVALID_KEY,
                    "Sĩ số tối đa (" + request.getMaxStudents() + " HV) không được nhỏ hơn số học viên hiện tại (" + current + " HV)");
        }

        if (request.getEndDate() != null) {
            if (request.getEndDate().isBefore(request.getStartDate())) {
                throw new AppException(ErrorCode.INVALID_KEY, "Ngày bế giảng không được diễn ra trước ngày khai giảng");
            }
            courseClass.setEndDate(request.getEndDate());
        }

        courseClass.setClassName(request.getClassName().trim());
        if (request.getClassNameEn() != null && !request.getClassNameEn().isBlank()) {
            courseClass.setClassNameEn(request.getClassNameEn().trim());
        }
        courseClass.setLearningFormat(request.getLearningFormat());
        if (request.getScheduleText() != null && !request.getScheduleText().isBlank()) {
            courseClass.setScheduleText(request.getScheduleText().trim());
        }
        courseClass.setRoomOrLink(request.getRoomOrLink() != null ? request.getRoomOrLink().trim() : null);
        courseClass.setStartDate(request.getStartDate());
        courseClass.setMaxStudents(request.getMaxStudents());
        courseClass.setStatus(request.getStatus());
        if (request.getTeacherId() != null) {
            courseClass.setTeacherId(request.getTeacherId());
        }
        if (request.getBannerUrl() != null) {
            courseClass.setBannerUrl(request.getBannerUrl().trim().isEmpty() ? null : request.getBannerUrl().trim());
        }

        CourseClass updated = courseClassRepository.save(courseClass);
        log.info("Updated class {}: name={}, max={}, status={}", updated.getClassCode(), updated.getClassName(), updated.getMaxStudents(), updated.getStatus());
        return courseMapper.toClassResponse(updated);
    }

    @Override
    @Transactional
    public CourseClassResponse updateClassStatus(Long classId, ClassStatus status) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));
        courseClass.setStatus(status);
        CourseClass savedClass = courseClassRepository.save(courseClass);
        log.info("Updated class {} status to {}", savedClass.getClassCode(), status);
        return courseMapper.toClassResponse(savedClass);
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
        courseClass.setStatus(ClassStatus.CLOSED);
        courseClassRepository.save(courseClass);
        log.info("Soft-deleted class {}", courseClass.getClassCode());
    }

    @Override
    public List<TeacherSummaryResponse> getActiveTeachers() {
        List<Account> teacherAccounts = accountRepository.findActiveTeachers();
        return teacherAccounts.stream().map(a -> {
            String fullName = a.getUserProfile() != null ? a.getUserProfile().getFullName() : a.getEmail();
            String avatarUrl = a.getUserProfile() != null ? a.getUserProfile().getAvatarUrl() : null;
            Integer toeicScore = null;
            String specialization = null;

            Optional<TeacherProfile> profileOpt = teacherProfileRepository.findById(a.getId());
            if (profileOpt.isPresent()) {
                toeicScore = profileOpt.get().getToeicScore();
                specialization = profileOpt.get().getSpecialization();
            }

            return TeacherSummaryResponse.builder()
                    .id(a.getId())
                    .fullName(fullName)
                    .email(a.getEmail())
                    .phoneNumber(a.getPhoneNumber())
                    .avatarUrl(avatarUrl)
                    .toeicScore(toeicScore)
                    .specialization(specialization)
                    .build();
        }).toList();
    }
}

