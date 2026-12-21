package com.phungvanlong.trektoeic.classroom.repository;

import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.Predicate;
import com.phungvanlong.trektoeic.classroom.dto.request.ClassroomFilterRequest;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ClassroomSpecification {

    private ClassroomSpecification() {
        // Private constructor
    }

    public static Specification<Classroom> filter(ClassroomFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Luôn lọc bỏ các bản ghi đã xóa mềm
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter != null) {
                if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                    String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                    predicates.add(cb.like(cb.lower(root.get("code")), pattern));
                }

                if (filter.getCampus() != null) {
                    predicates.add(cb.equal(root.get("campus"), filter.getCampus()));
                }

                if (filter.getRoomType() != null) {
                    predicates.add(cb.equal(root.get("roomType"), filter.getRoomType()));
                }

                if (filter.getStatus() != null) {
                    predicates.add(cb.equal(root.get("status"), filter.getStatus()));
                }

                if (filter.getMinCapacity() != null && filter.getMinCapacity() > 0) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("capacity"), filter.getMinCapacity()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
