package com.phungvanlong.trektoeic.course.repository;

import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA Specification builder for filtering courses in the catalog.
 */
public final class CourseSpecification {
    private CourseSpecification() {
        // Prevent instantiation
    }

    public static Specification<Course> filter(CourseFilterRequest filter) {
        return (root, query, criteriaBuilder) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("category", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            // 1. Soft delete check
            predicates.add(criteriaBuilder.isFalse(root.get("isDeleted")));

            // 2. Active status check
            predicates.add(criteriaBuilder.equal(root.get("status"), CourseStatus.ACTIVE));

            if (filter != null) {
                if (filter.getCourseId() != null) {
                    predicates.add(criteriaBuilder.equal(root.get("id"), filter.getCourseId()));
                }

                // 3. Keyword filter on courseName or courseCode
                if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                    String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                    Predicate namePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("courseName")), pattern);
                    Predicate codePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("courseCode")), pattern);
                    Predicate englishNamePredicate = criteriaBuilder.like(
                            criteriaBuilder.lower(root.get("courseNameEn")), pattern);
                    predicates.add(criteriaBuilder.or(namePredicate, codePredicate, englishNamePredicate));
                }

                // 4. Target score filter (e.g. 450, 650, 800)
                if (filter.getTargetScore() != null && filter.getTargetScore() > 0) {
                    predicates.add(criteriaBuilder.equal(root.get("targetScore"), filter.getTargetScore()));
                }

                // 5. Category filter
                if (filter.getCategoryId() != null) {
                    predicates.add(criteriaBuilder.equal(root.get("category").get("id"), filter.getCategoryId()));
                }

            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

