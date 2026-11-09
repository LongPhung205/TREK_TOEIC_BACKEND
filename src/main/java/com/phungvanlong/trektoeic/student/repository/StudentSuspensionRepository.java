package com.phungvanlong.trektoeic.student.repository;

import com.phungvanlong.trektoeic.student.entity.StudentSuspension;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentSuspensionRepository extends JpaRepository<StudentSuspension, Long>, JpaSpecificationExecutor<StudentSuspension> {

    List<StudentSuspension> findByStudentIdAndIsDeletedFalse(Long studentId);

    List<StudentSuspension> findByCourseClassIdAndIsDeletedFalse(Long classId);

    List<StudentSuspension> findByStatusAndIsDeletedFalse(SuspensionStatus status);

    List<StudentSuspension> findAllByIsDeletedFalseOrderByCreatedAtDesc();
}
