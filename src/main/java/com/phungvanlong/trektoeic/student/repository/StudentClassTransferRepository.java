package com.phungvanlong.trektoeic.student.repository;

import com.phungvanlong.trektoeic.student.entity.StudentClassTransfer;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentClassTransferRepository extends JpaRepository<StudentClassTransfer, Long>, JpaSpecificationExecutor<StudentClassTransfer> {

    List<StudentClassTransfer> findByStudentIdAndIsDeletedFalse(Long studentId);

    List<StudentClassTransfer> findByFromClassIdAndIsDeletedFalse(Long fromClassId);

    List<StudentClassTransfer> findByToClassIdAndIsDeletedFalse(Long toClassId);

    List<StudentClassTransfer> findByStatusAndIsDeletedFalse(TransferStatus status);

    List<StudentClassTransfer> findAllByIsDeletedFalseOrderByCreatedAtDesc();
}
