package com.phungvanlong.trektoeic.teacher.repository;

import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HomeworkAssignmentRepository extends JpaRepository<HomeworkAssignment, Long> {

    List<HomeworkAssignment> findByCourseClassIdAndIsDeletedFalseOrderByDueDateDesc(Long classId);

    List<HomeworkAssignment> findByCourseClassIdAndStatusAndIsDeletedFalseOrderByDueDateDesc(Long classId, AssignmentStatus status);

    Optional<HomeworkAssignment> findByIdAndIsDeletedFalse(Long id);

    long countByCourseClassIdAndIsDeletedFalse(Long classId);
}

