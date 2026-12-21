package com.phungvanlong.trektoeic.course.repository;

import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassFilterRequest;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import com.phungvanlong.trektoeic.account.entity.Account;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.JoinType;

public final class CourseClassSpecification {

    private CourseClassSpecification() {
        // Prevent instantiation
    }

    public static Specification<CourseClass> filter(ClassFilterRequest filter) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("course", JoinType.LEFT);
                Fetch<CourseClass, Account> teacherFetch = root.fetch("teacher", JoinType.LEFT);
                teacherFetch.fetch("userProfile", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            // 1. Soft delete filter
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter != null) {
                // 2. Keyword filter on classCode, className, or classNameEn
                if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                    String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                    Predicate codePredicate = cb.like(cb.lower(root.get("classCode")), pattern);
                    Predicate namePredicate = cb.like(cb.lower(root.get("className")), pattern);
                    predicates.add(cb.or(codePredicate, namePredicate));
                }

                // 3. Course filter
                if (filter.getCourseId() != null) {
                    predicates.add(cb.equal(root.get("course").get("id"), filter.getCourseId()));
                }

                // 3.1. Teacher filter
                if (filter.getTeacherId() != null) {
                    predicates.add(cb.equal(root.get("teacherId"), filter.getTeacherId()));
                }

                // 4. Status filter
                if (filter.getStatus() != null) {
                    predicates.add(cb.equal(root.get("status"), filter.getStatus()));
                }

                // 5. Format filter
                if (filter.getLearningFormat() != null) {
                    predicates.add(cb.equal(root.get("learningFormat"), filter.getLearningFormat()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
