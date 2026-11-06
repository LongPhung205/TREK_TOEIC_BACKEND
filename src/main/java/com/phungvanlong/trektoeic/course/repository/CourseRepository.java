package com.phungvanlong.trektoeic.course.repository;

import com.phungvanlong.trektoeic.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for Course with Specification query support.
 */
@Repository
public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    Optional<Course> findByCourseCodeAndIsDeletedFalse(String courseCode);

    boolean existsByCourseCodeAndIsDeletedFalse(String courseCode);

    Optional<Course> findByIdAndIsDeletedFalse(Long id);

    long countByIsDeletedFalse();
}
