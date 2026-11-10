package com.phungvanlong.trektoeic.attendance.repository;

import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassAttendanceRepository extends JpaRepository<ClassAttendance, Long> {

    List<ClassAttendance> findByCourseClassIdAndSessionOrderAndIsDeletedFalse(Long classId, Integer sessionOrder);

    List<ClassAttendance> findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderBySessionOrderAsc(Long classId, Long studentId);

    List<ClassAttendance> findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderBySessionOrderDesc(Long classId, Long studentId);

    List<ClassAttendance> findByCourseClassIdAndIsDeletedFalseOrderBySessionOrderAsc(Long classId);

    Optional<ClassAttendance> findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(Long classId, Long studentId, Integer sessionOrder);

    long countByCourseClassIdAndStudentIdAndStatusAndIsDeletedFalse(Long classId, Long studentId, AttendanceStatus status);

    long countByCourseClassIdAndStudentIdAndIsDeletedFalse(Long classId, Long studentId);
}

