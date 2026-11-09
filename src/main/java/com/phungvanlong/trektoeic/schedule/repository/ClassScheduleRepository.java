package com.phungvanlong.trektoeic.schedule.repository;

import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {

    List<ClassSchedule> findByCourseClassIdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(Long classId);

    void deleteByCourseClassId(Long classId);
}
