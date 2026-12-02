package com.phungvanlong.trektoeic.teacher.repository;

import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentHomeworkSubmissionRepository extends JpaRepository<StudentHomeworkSubmission, Long> {

    List<StudentHomeworkSubmission> findByAssignmentIdAndIsDeletedFalseOrderBySubmissionTimeDesc(Long assignmentId);

    Optional<StudentHomeworkSubmission> findByAssignmentIdAndStudentIdAndIsDeletedFalse(Long assignmentId, Long studentId);

    Optional<StudentHomeworkSubmission> findByIdAndIsDeletedFalse(Long id);

    List<StudentHomeworkSubmission> findByStudentIdAndIsDeletedFalseOrderBySubmissionTimeDesc(Long studentId);

    long countByAssignmentIdAndIsDeletedFalse(Long assignmentId);

    long countByStudentIdAndAssignmentCourseClassIdAndIsDeletedFalse(Long studentId, Long classId);
}

