package com.phungvanlong.trektoeic.course.repository;

import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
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
                // 3. Keyword filter on courseName or courseCode
                if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                    String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                    Predicate namePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("courseName")), pattern);
                    Predicate codePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("courseCode")), pattern);
                    predicates.add(criteriaBuilder.or(namePredicate, codePredicate));
                }

                // 4. Target score filter (e.g. 450, 650, 800)
                if (filter.getTargetScore() != null && filter.getTargetScore() > 0) {
                    predicates.add(criteriaBuilder.equal(root.get("targetScore"), filter.getTargetScore()));
                }

                // 5. Category filter
                if (filter.getCategoryId() != null) {
                    predicates.add(criteriaBuilder.equal(root.get("category").get("id"), filter.getCategoryId()));
                }

                // 6. Learning format filter (ONLINE / OFFLINE)
                // Note: CRITICAL FIX - Enforce query.distinct(true) when joining CourseClass
                // to avoid duplicating Course rows and corrupting totalElements in pagination!
                if (filter.getLearningFormat() != null) {
                    query.distinct(true);
                    Join<Course, CourseClass> classJoin = root.join("classes", JoinType.INNER);
                    predicates.add(criteriaBuilder.equal(classJoin.get("learningFormat"), filter.getLearningFormat()));
                    predicates.add(criteriaBuilder.isFalse(classJoin.get("isDeleted")));
                }
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

