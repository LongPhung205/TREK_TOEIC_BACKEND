package com.phungvanlong.trektoeic.attendance.repository;

import com.phungvanlong.trektoeic.attendance.entity.ClassAttendanceAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassAttendanceAuditRepository extends JpaRepository<ClassAttendanceAudit, Long> {

    @Query("""
        select audit
        from ClassAttendanceAudit audit
        join fetch audit.attendance attendance
        join fetch audit.courseClass courseClass
        join fetch audit.student student
        left join fetch student.userProfile studentProfile
        left join fetch audit.actor actor
        left join fetch actor.userProfile actorProfile
        where courseClass.id = :classId
          and audit.sessionOrder = :sessionNumber
        order by audit.changedAt desc, audit.id desc
        """)
    List<ClassAttendanceAudit> findSessionHistory(
        @Param("classId") Long classId,
        @Param("sessionNumber") Integer sessionNumber
    );
}
