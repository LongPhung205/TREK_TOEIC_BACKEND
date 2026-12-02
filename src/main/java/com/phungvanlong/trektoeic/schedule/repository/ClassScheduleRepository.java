package com.phungvanlong.trektoeic.schedule.repository;

import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {

    @EntityGraph(attributePaths = {"defaultClassroom"})
    List<ClassSchedule> findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(Long classId);

    @EntityGraph(attributePaths = {"defaultClassroom"})
    List<ClassSchedule> findByCourseClassIdInAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(List<Long> classIds);

    void deleteByCourseClassId(Long classId);
}
