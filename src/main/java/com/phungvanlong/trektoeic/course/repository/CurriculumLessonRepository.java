package com.phungvanlong.trektoeic.course.repository;

import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurriculumLessonRepository extends JpaRepository<CurriculumLesson, Long> {

    List<CurriculumLesson> findByCourseIdAndIsDeletedFalseOrderBySessionOrderAsc(Long courseId);

    Optional<CurriculumLesson> findByCourseIdAndSessionOrderAndIsDeletedFalse(Long courseId, Integer sessionOrder);

    Optional<CurriculumLesson> findByIdAndIsDeletedFalse(Long id);

    long countByCourseIdAndIsDeletedFalse(Long courseId);
}

