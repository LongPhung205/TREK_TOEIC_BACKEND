package com.phungvanlong.trektoeic.teacher.service.impl;

import lombok.*;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.GradeSubmissionRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.SubmitHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.UpdateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkTestPartRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkAttachmentRequest;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkTestPart;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAttachment;
import com.phungvanlong.trektoeic.teacher.enums.HomeworkAttachmentType;
import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.SubmissionStatus;
import com.phungvanlong.trektoeic.teacher.mapper.TeacherMapper;
import com.phungvanlong.trektoeic.teacher.repository.HomeworkAssignmentRepository;
import com.phungvanlong.trektoeic.teacher.repository.StudentHomeworkSubmissionRepository;
import com.phungvanlong.trektoeic.teacher.service.HomeworkService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class HomeworkServiceImpl implements HomeworkService {

    private final HomeworkAssignmentRepository homeworkAssignmentRepository;
    private final StudentHomeworkSubmissionRepository studentHomeworkSubmissionRepository;
    private final CourseClassRepository courseClassRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AccountRepository accountRepository;
    private final CurriculumLessonRepository curriculumLessonRepository;
    private final ToeicTestRepository toeicTestRepository;
    private final QuestionRepository questionRepository;
    private final TeacherMapper teacherMapper;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public List<HomeworkAssignmentResponse> getHomeworkByClass(Long classId) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(classId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + classId));
        requireClassReadAccess(courseClass);

        return homeworkAssignmentRepository.findByCourseClassIdAndIsDeletedFalseOrderByDueDateDesc(classId)
            .stream()
            .map(this::mapToAssignmentResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public HomeworkAssignmentResponse getHomeworkById(Long assignmentId) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));
        requireClassReadAccess(assignment.getCourseClass());
        return mapToAssignmentResponse(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public String createAttachmentDownloadUrl(Long assignmentId, Integer attachmentIndex) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND));
        if (!isAdminRequest() && !isAssignedTeacher(assignment)) {
            throw new AccessDeniedException("Only the assigned teacher or an administrator can download the answer key");
        }
        List<HomeworkAttachment> attachments = assignment.getAttachments();
        if (attachments == null || attachmentIndex == null || attachmentIndex < 0 || attachmentIndex >= attachments.size()) {
            throw new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Homework attachment was not found");
        }
        HomeworkAttachment attachment = attachments.get(attachmentIndex);
        if (attachment.getType() != HomeworkAttachmentType.ANSWER_KEY || !isPrivateAnswerKey(assignment, attachment.getUrl())) {
            throw new AccessDeniedException("This attachment is not an available private answer key");
        }
        return fileStorageService.createPrivateDownloadUrl(attachment.getUrl());
    }

    @Override
    public HomeworkAssignmentResponse createHomework(Long teacherId, CreateHomeworkRequest request) {
        CourseClass courseClass = courseClassRepository.findById(request.getClassId())
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + request.getClassId()));
        if (!isAdminRequest() && !teacherId.equals(courseClass.getTeacherId())) {
            throw new AccessDeniedException("You are not assigned to this class");
        }

        Account currentUser = accountRepository.findById(teacherId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin giảng viên"));
        Account teacher = isAdminRequest() && courseClass.getTeacherId() != null
            ? accountRepository.findById(courseClass.getTeacherId()).orElse(currentUser)
            : currentUser;

        CurriculumLesson lesson = null;
        if (request.getCurriculumId() != null) {
            lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(request.getCurriculumId()).orElse(null);
        }

        HomeworkAssignment assignment = HomeworkAssignment.builder()
            .courseClass(courseClass)
            .teacher(teacher)
            .curriculumLesson(lesson)
            .sessionOrder(request.getSessionOrder() != null ? request.getSessionOrder() : (lesson != null ? lesson.getSessionOrder() : null))
            .title(request.getTitle().trim())
            .assignmentType(request.getAssignmentType())
            .testId(resolveLegacyTestId(request.getTestId(), request.getTestParts()))
            .testParts(resolveTestParts(request.getTestParts()))
            .questionIds(resolveHomeworkQuestionIds(request.getQuestionIds()))
            .attachments(resolveAttachments(request.getAttachments(), courseClass.getId()))
            .dueDate(request.getDueDate())
            .allowLateSubmission(request.getAllowLateSubmission() != null ? request.getAllowLateSubmission() : true)
            .maxScore(request.getMaxScore() != null ? request.getMaxScore() : 100)
            .instructions(request.getInstructions())
            .status(AssignmentStatus.PUBLISHED)
            .build();

        HomeworkAssignment saved = homeworkAssignmentRepository.save(assignment);
        log.info("Created homework assignment {} for class {}", saved.getId(), courseClass.getId());

        return mapToAssignmentResponse(saved);
    }

    @Override
    public HomeworkAssignmentResponse updateHomework(Long assignmentId, UpdateHomeworkRequest request) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));
        if (!isAdminRequest() && !isAssignedTeacher(assignment)) {
            throw new AccessDeniedException("You are not assigned to this class");
        }

        if (request.getCurriculumId() != null) {
            CurriculumLesson lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(request.getCurriculumId()).orElse(null);
            assignment.setCurriculumLesson(lesson);
        }

        if (request.getSessionOrder() != null) {
            assignment.setSessionOrder(request.getSessionOrder());
        }

        assignment.setTitle(request.getTitle().trim());
        assignment.setAssignmentType(request.getAssignmentType());
        assignment.setTestId(resolveLegacyTestId(request.getTestId(), request.getTestParts()));
        if (request.getTestParts() != null) {
            assignment.setTestParts(resolveTestParts(request.getTestParts()));
        }
        if (request.getQuestionIds() != null) {
            assignment.setQuestionIds(resolveHomeworkQuestionIds(request.getQuestionIds()));
        }
        if (request.getAttachments() != null) {
            assignment.setAttachments(resolveAttachments(request.getAttachments(), assignment.getCourseClass().getId()));
        }
        assignment.setDueDate(request.getDueDate());
        if (request.getAllowLateSubmission() != null) {
            assignment.setAllowLateSubmission(request.getAllowLateSubmission());
        }
        if (request.getMaxScore() != null) {
            assignment.setMaxScore(request.getMaxScore());
        }
        assignment.setInstructions(request.getInstructions());
        if (request.getStatus() != null) {
            assignment.setStatus(request.getStatus());
        }

        HomeworkAssignment updated = homeworkAssignmentRepository.save(assignment);
        return mapToAssignmentResponse(updated);
    }

    @Override
    public void deleteHomework(Long assignmentId) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));
        requireTeacherOrAdmin(assignment.getCourseClass());
        assignment.setDeleted(true);
        homeworkAssignmentRepository.save(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HomeworkSubmissionResponse> getSubmissionsByAssignment(Long assignmentId) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));
        requireTeacherOrAdmin(assignment.getCourseClass());

        return studentHomeworkSubmissionRepository.findByAssignmentIdAndIsDeletedFalseOrderBySubmissionTimeDesc(assignmentId)
            .stream()
            .map(this::mapToSubmissionResponse)
            .collect(Collectors.toList());
    }

    @Override
    public HomeworkSubmissionResponse submitHomework(Long studentId, Long assignmentId, SubmitHomeworkRequest request) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));

        Account student = accountRepository.findById(studentId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin học viên"));
        requireStudentEnrollment(assignment.getCourseClass(), studentId);

        LocalDateTime now = LocalDateTime.now();
        boolean isLate = now.isAfter(assignment.getDueDate());

        if (isLate && !Boolean.TRUE.equals(assignment.getAllowLateSubmission())) {
            throw new AppException(ErrorCode.SUBMISSION_PAST_DUE, "Bài tập đã hết hạn nộp và không cho phép nộp muộn");
        }

        Double calculatedScore = request.getScore();
        if (calculatedScore != null && isLate) {
            // Deduct 10% for late submission
            calculatedScore = Math.max(0.0, Math.round((calculatedScore * 0.9) * 10.0) / 10.0);
        }

        SubmissionStatus status = calculatedScore != null ? SubmissionStatus.GRADED : SubmissionStatus.SUBMITTED;

        Optional<StudentHomeworkSubmission> existingOpt = studentHomeworkSubmissionRepository
            .findByAssignmentIdAndStudentIdAndIsDeletedFalse(assignmentId, studentId);

        StudentHomeworkSubmission submission;
        if (existingOpt.isPresent()) {
            submission = existingOpt.get();
            submission.setSubmissionTime(now);
            submission.setIsLate(isLate);
            submission.setSubmissionData(request.getSubmissionData());
            if (calculatedScore != null) {
                submission.setScore(calculatedScore);
                submission.setStatus(status);
            }
        } else {
            submission = StudentHomeworkSubmission.builder()
                .assignment(assignment)
                .student(student)
                .submissionTime(now)
                .isLate(isLate)
                .submissionData(request.getSubmissionData())
                .score(calculatedScore)
                .status(status)
                .build();
        }

        StudentHomeworkSubmission saved = studentHomeworkSubmissionRepository.save(submission);

        // Update student homework completion rate
        updateStudentHomeworkCompletionRate(assignment.getCourseClass().getId(), studentId);

        return mapToSubmissionResponse(saved);
    }

    @Override
    public HomeworkSubmissionResponse gradeSubmission(Long teacherId, Long submissionId, GradeSubmissionRequest request) {
        StudentHomeworkSubmission submission = studentHomeworkSubmissionRepository.findByIdAndIsDeletedFalse(submissionId)
            .orElseThrow(() -> new AppException(ErrorCode.SUBMISSION_NOT_FOUND, "Không tìm thấy bài nộp với ID: " + submissionId));
        requireTeacherOrAdmin(submission.getAssignment().getCourseClass());

        Account teacher = accountRepository.findById(teacherId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy tài khoản giáo viên"));

        submission.setScore(request.getScore());
        submission.setTeacherFeedback(request.getTeacherFeedback());
        submission.setGradedBy(teacher);
        submission.setGradedAt(LocalDateTime.now());
        submission.setStatus(SubmissionStatus.GRADED);

        StudentHomeworkSubmission graded = studentHomeworkSubmissionRepository.save(submission);

        // Update student homework completion rate
        updateStudentHomeworkCompletionRate(submission.getAssignment().getCourseClass().getId(), submission.getStudent().getId());

        return mapToSubmissionResponse(graded);
    }

    @Override
    public void remindHomework(Long assignmentId) {
        HomeworkAssignment assignment = homeworkAssignmentRepository.findByIdAndIsDeletedFalse(assignmentId)
            .orElseThrow(() -> new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId));
        requireTeacherOrAdmin(assignment.getCourseClass());

        List<CourseEnrollment> enrollments = courseEnrollmentRepository.findByCourseClassIdAndIsDeletedFalse(assignment.getCourseClass().getId());
        List<StudentHomeworkSubmission> submissions = studentHomeworkSubmissionRepository.findByAssignmentIdAndIsDeletedFalseOrderBySubmissionTimeDesc(assignmentId);

        List<Long> submittedStudentIds = submissions.stream().map(s -> s.getStudent().getId()).toList();

        long remindedCount = 0;
        for (CourseEnrollment e : enrollments) {
            if (e.getAccountId() != null && !submittedStudentIds.contains(e.getAccountId())) {
                remindedCount++;
                log.info("Reminding student {} (email: {}) about homework '{}' deadline {}",
                    e.getAccountId(), e.getStudentEmail(), assignment.getTitle(), assignment.getDueDate());
            }
        }

        log.info("Sent homework reminders to {} unsubmitted students for assignment {}", remindedCount, assignmentId);
    }

    private void updateStudentHomeworkCompletionRate(Long classId, Long studentId) {
        long totalAssignments = homeworkAssignmentRepository.countByCourseClassIdAndIsDeletedFalse(classId);
        if (totalAssignments == 0) return;

        long submittedCount = studentHomeworkSubmissionRepository
            .countByStudentIdAndAssignmentCourseClassIdAndIsDeletedFalse(studentId, classId);

        double rate = Math.round((submittedCount * 100.0 / totalAssignments) * 10.0) / 10.0;

        Optional<CourseEnrollment> enrollmentOpt = courseEnrollmentRepository
            .findByCourseClassIdAndAccountIdAndIsDeletedFalse(classId, studentId);

        if (enrollmentOpt.isPresent()) {
            CourseEnrollment enrollment = enrollmentOpt.get();
            enrollment.setHomeworkCompletionRate(rate);

            // If missing assignments >= 3 or rate < 50% -> flag warning
            if (rate < 50.0 && totalAssignments >= 3) {
                if (enrollment.getRiskWarningLevel() == RiskWarningLevel.WARNING_ATTENDANCE) {
                    enrollment.setRiskWarningLevel(RiskWarningLevel.CRITICAL);
                } else if (enrollment.getRiskWarningLevel() == RiskWarningLevel.NORMAL) {
                    enrollment.setRiskWarningLevel(RiskWarningLevel.WARNING_HOMEWORK);
                }
                enrollment.setAcademicStatus(AcademicStatus.AT_RISK);
            }

            courseEnrollmentRepository.save(enrollment);
        }
    }

    private HomeworkAssignmentResponse mapToAssignmentResponse(HomeworkAssignment entity) {
        long totalSubmissions = studentHomeworkSubmissionRepository.countByAssignmentIdAndIsDeletedFalse(entity.getId());
        HomeworkAssignmentResponse response = teacherMapper.toAssignmentResponse(entity, totalSubmissions);
        if (response.getAttachments() != null) {
            List<HomeworkAttachmentRequest> visibleAttachments = new ArrayList<>();
            for (int index = 0; index < response.getAttachments().size(); index++) {
                HomeworkAttachmentRequest attachment = response.getAttachments().get(index);
                if (isStudentRequest()) {
                    if (attachment.getType() == HomeworkAttachmentType.MATERIAL) visibleAttachments.add(attachment);
                } else if (attachment.getType() == HomeworkAttachmentType.ANSWER_KEY) {
                    if (isAdminRequest() || isAssignedTeacher(entity)) {
                        visibleAttachments.add(new HomeworkAttachmentRequest(attachment.getName(),
                            "/api/v1/teacher/homework/" + entity.getId() + "/attachments/" + index,
                            attachment.getType()));
                    }
                } else {
                    visibleAttachments.add(attachment);
                }
            }
            response.setAttachments(visibleAttachments);
        }
        return response;
    }

    private List<HomeworkAttachment> resolveAttachments(List<HomeworkAttachmentRequest> requests, Long classId) {
        if (requests == null || requests.isEmpty()) return new ArrayList<>();
        return requests.stream().map(request -> {
            if (request == null || request.getType() == null || request.getName() == null || request.getName().isBlank()
                || request.getUrl() == null || request.getUrl().isBlank()) {
                throw new IllegalArgumentException("Homework attachments require a file name, URL, and type");
            }
            String url = request.getUrl().trim();
            if (request.getType() == HomeworkAttachmentType.ANSWER_KEY) {
                if (!url.startsWith("private://homework/answer-keys/" + classId + "/")) {
                    throw new IllegalArgumentException("Answer keys must be uploaded to the private homework storage");
                }
            } else if (url.startsWith("private://") || !(url.startsWith("/") || url.startsWith("https://") || url.startsWith("http://"))) {
                throw new IllegalArgumentException("Homework attachment URL must be an HTTP(S) or application-relative URL");
            }
            return new HomeworkAttachment(request.getName().trim(), url, request.getType());
        }).toList();
    }

    private boolean isStudentRequest() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()));
    }

    private boolean isAdminRequest() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private boolean isAssignedTeacher(HomeworkAssignment assignment) {
        return assignment.getCourseClass() != null && isAssignedTeacher(assignment.getCourseClass());
    }

    private boolean isAssignedTeacher(CourseClass courseClass) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = com.phungvanlong.trektoeic.common.util.SecurityUtils.getCurrentUserId();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_TEACHER".equals(authority.getAuthority()))
            && userId != null && userId.equals(courseClass.getTeacherId());
    }

    private void requireClassReadAccess(CourseClass courseClass) {
        if (isAdminRequest() || isAssignedTeacher(courseClass)) return;
        if (isStudentRequest()) {
            requireStudentEnrollment(courseClass, com.phungvanlong.trektoeic.common.util.SecurityUtils.getCurrentUserId());
            return;
        }
        throw new AccessDeniedException("You are not allowed to access this class");
    }

    private void requireTeacherOrAdmin(CourseClass courseClass) {
        if (!isAdminRequest() && !isAssignedTeacher(courseClass)) {
            throw new AccessDeniedException("Only the assigned teacher or an administrator can manage this homework");
        }
    }

    private void requireStudentEnrollment(CourseClass courseClass, Long studentId) {
        if (courseClass == null || studentId == null || courseEnrollmentRepository
            .findByCourseClassIdAndAccountIdAndIsDeletedFalse(courseClass.getId(), studentId).isEmpty()) {
            throw new AccessDeniedException("Student is not enrolled in this class");
        }
    }

    private boolean isPrivateAnswerKey(HomeworkAssignment assignment, String url) {
        return url != null && url.startsWith("private://homework/answer-keys/" + assignment.getCourseClass().getId() + "/");
    }

    private Long resolveLegacyTestId(Long legacyTestId, List<HomeworkTestPartRequest> selections) {
        return selections != null && !selections.isEmpty() ? selections.get(0).getTestId() : legacyTestId;
    }

    private List<HomeworkTestPart> resolveTestParts(List<HomeworkTestPartRequest> selections) {
        if (selections == null || selections.isEmpty()) return new ArrayList<>();
        List<HomeworkTestPart> parts = new ArrayList<>();
        for (HomeworkTestPartRequest selection : selections) {
            ToeicTest test = toeicTestRepository.findById(selection.getTestId())
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
            if (test.getStatus() != TestStatus.PUBLISHED) {
                throw new AppException(ErrorCode.TEST_NOT_PUBLISHED);
            }
            boolean partExists = test.getTestQuestions().stream()
                .anyMatch(testQuestion -> testQuestion.getQuestion().getPartNumber().equals(selection.getPartNumber()));
            if (!partExists) {
                throw new IllegalArgumentException("Selected part is not available in test " + test.getId());
            }
            parts.add(new HomeworkTestPart(test, selection.getPartNumber()));
        }
        return parts;
    }

    private List<Long> resolveHomeworkQuestionIds(List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) return new ArrayList<>();
        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(questionIds));
        for (Long questionId : uniqueIds) {
            if (questionId == null || questionRepository.findByIdAndIsDeletedFalse(questionId).isEmpty()) {
                throw new IllegalArgumentException("Selected homework question does not exist: " + questionId);
            }
        }
        return uniqueIds;
    }

    private HomeworkSubmissionResponse mapToSubmissionResponse(StudentHomeworkSubmission entity) {
        return teacherMapper.toSubmissionResponse(entity);
    }
}
