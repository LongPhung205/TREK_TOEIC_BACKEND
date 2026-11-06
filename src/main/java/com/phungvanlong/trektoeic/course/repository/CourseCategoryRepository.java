package com.phungvanlong.trektoeic.course.repository;

import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for CourseCategory.
 */
@Repository
public interface CourseCategoryRepository extends JpaRepository<CourseCategory, Long> {

    List<CourseCategory> findAllByIsDeletedFalse();

    Optional<CourseCategory> findByCategoryCodeAndIsDeletedFalse(String categoryCode);
}

