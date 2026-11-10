package com.phungvanlong.trektoeic.teacher.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.GradeSubmissionRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.SubmitHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.UpdateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.SubmissionStatus;
import com.phungvanlong.trektoeic.teacher.repository.HomeworkAssignmentRepository;
import com.phungvanlong.trektoeic.teacher.repository.StudentHomeworkSubmissionRepository;
import com.phungvanlong.trektoeic.teacher.service.HomeworkService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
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

    @Override
    @Transactional(readOnly = true)
    public List<HomeworkAssignmentResponse> getHomeworkByClass(Long classId) {
        if (!courseClassRepository.existsById(classId)) {
            throw new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + classId);
        }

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
        return mapToAssignmentResponse(assignment);
    }

    @Override
    public HomeworkAssignmentResponse createHomework(Long teacherId, CreateHomeworkRequest request) {
        CourseClass courseClass = courseClassRepository.findById(request.getClassId())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND, "Không tìm thấy lớp học với ID: " + request.getClassId()));

        Account teacher = accountRepository.findById(teacherId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin giảng viên"));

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
                .testId(request.getTestId())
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

        if (request.getCurriculumId() != null) {
            CurriculumLesson lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(request.getCurriculumId()).orElse(null);
            assignment.setCurriculumLesson(lesson);
        }

        if (request.getSessionOrder() != null) {
            assignment.setSessionOrder(request.getSessionOrder());
        }

        assignment.setTitle(request.getTitle().trim());
        assignment.setAssignmentType(request.getAssignmentType());
        assignment.setTestId(request.getTestId());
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
        assignment.setDeleted(true);
        homeworkAssignmentRepository.save(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HomeworkSubmissionResponse> getSubmissionsByAssignment(Long assignmentId) {
        if (!homeworkAssignmentRepository.existsById(assignmentId)) {
            throw new AppException(ErrorCode.HOMEWORK_NOT_FOUND, "Không tìm thấy bài tập với ID: " + assignmentId);
        }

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
        String teacherName = entity.getTeacher() != null ? entity.getTeacher().getEmail() : "Giáo viên";
        String classCode = entity.getCourseClass() != null ? entity.getCourseClass().getClassCode() : "";

        long totalSubmissions = studentHomeworkSubmissionRepository.countByAssignmentIdAndIsDeletedFalse(entity.getId());

        return HomeworkAssignmentResponse.builder()
                .id(entity.getId())
                .classId(entity.getCourseClass().getId())
                .classCode(classCode)
                .teacherId(entity.getTeacher().getId())
                .teacherName(teacherName)
                .curriculumId(entity.getCurriculumLesson() != null ? entity.getCurriculumLesson().getId() : null)
                .sessionOrder(entity.getSessionOrder())
                .title(entity.getTitle())
                .assignmentType(entity.getAssignmentType())
                .assignmentTypeDescription(entity.getAssignmentType().getDescription())
                .testId(entity.getTestId())
                .dueDate(entity.getDueDate())
                .allowLateSubmission(entity.getAllowLateSubmission())
                .maxScore(entity.getMaxScore())
                .instructions(entity.getInstructions())
                .status(entity.getStatus())
                .statusDescription(entity.getStatus().getDescription())
                .totalSubmissions(totalSubmissions)
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private HomeworkSubmissionResponse mapToSubmissionResponse(StudentHomeworkSubmission entity) {
        String studentName = entity.getStudent() != null ? entity.getStudent().getEmail() : "";
        String studentEmail = entity.getStudent() != null ? entity.getStudent().getEmail() : "";
        String gradedByName = entity.getGradedBy() != null ? entity.getGradedBy().getEmail() : null;

        return HomeworkSubmissionResponse.builder()
                .id(entity.getId())
                .assignmentId(entity.getAssignment().getId())
                .assignmentTitle(entity.getAssignment().getTitle())
                .studentId(entity.getStudent().getId())
                .studentName(studentName)
                .studentEmail(studentEmail)
                .submissionTime(entity.getSubmissionTime())
                .score(entity.getScore())
                .isLate(entity.getIsLate())
                .submissionData(entity.getSubmissionData())
                .teacherFeedback(entity.getTeacherFeedback())
                .gradedById(entity.getGradedBy() != null ? entity.getGradedBy().getId() : null)
                .gradedByName(gradedByName)
                .gradedAt(entity.getGradedAt())
                .status(entity.getStatus())
                .statusDescription(entity.getStatus().getDescription())
                .build();
    }
}

