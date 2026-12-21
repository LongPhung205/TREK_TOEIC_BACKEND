package com.phungvanlong.trektoeic.attendance.repository;

import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import com.phungvanlong.trektoeic.account.entity.Account;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA Specification builder for filtering attendance records.
 */
public final class AttendanceRecordSpecification {

    public static final String FIELD_CHECK_IN_TIME = "checkInTime";

    private AttendanceRecordSpecification() {
        // Prevent instantiation
    }

    public static Specification<AttendanceRecord> filter(
            Long campusId,
            Long teacherId,
            AttendanceRecordStatus status,
            LocalDateTime fromTime,
            LocalDateTime toTime
    ) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("shift", JoinType.LEFT);
                Fetch<AttendanceRecord, Account> teacherFetch = root.fetch("teacher", JoinType.LEFT);
                teacherFetch.fetch("userProfile", JoinType.LEFT);
                root.fetch("campus", JoinType.LEFT);
                root.fetch("checkInCredential", JoinType.LEFT);
                root.fetch("checkOutCredential", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();
            if (campusId != null) {
                predicates.add(cb.equal(root.get("campus").get("id"), campusId));
            }
            if (teacherId != null) {
                predicates.add(cb.equal(root.get("teacher").get("id"), teacherId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("attendanceStatus"), status));
            }
            if (fromTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get(FIELD_CHECK_IN_TIME), fromTime));
            }
            if (toTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get(FIELD_CHECK_IN_TIME), toTime));
            }

            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
