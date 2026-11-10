package com.phungvanlong.trektoeic.teacher.repository;

import com.phungvanlong.trektoeic.teacher.entity.StudentEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentEvaluationRepository extends JpaRepository<StudentEvaluation, Long> {

    List<StudentEvaluation> findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderByEvaluatedAtDesc(Long classId, Long studentId);

    List<StudentEvaluation> findByStudentIdAndIsDeletedFalseOrderByEvaluatedAtDesc(Long studentId);

    Optional<StudentEvaluation> findByIdAndIsDeletedFalse(Long id);
}

