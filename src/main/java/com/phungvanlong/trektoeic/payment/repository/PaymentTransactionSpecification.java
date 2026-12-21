package com.phungvanlong.trektoeic.payment.repository;

import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.enums.ReconciliationType;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA Specification builder for filtering payment transactions during reconciliation.
 */
public final class PaymentTransactionSpecification {

    private PaymentTransactionSpecification() {
        // Prevent instantiation
    }

    public static Specification<PaymentTransaction> filter(
            PaymentStatus status,
            String methodCode,
            ReconciliationType reconciliationType
    ) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                Fetch<PaymentTransaction, CourseEnrollment> enrFetch = root.fetch("enrollment", JoinType.LEFT);
                Fetch<?, ?> ccFetch = enrFetch.fetch("courseClass", JoinType.LEFT);
                ccFetch.fetch("course", JoinType.LEFT);
                root.fetch("account", JoinType.LEFT);
                root.fetch("method", JoinType.LEFT);
                root.fetch("reconciledBy", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (methodCode != null && !methodCode.isBlank() && !"ALL".equalsIgnoreCase(methodCode)) {
                predicates.add(cb.equal(cb.upper(root.get("method").get("methodCode")), methodCode.trim().toUpperCase()));
            }
            if (reconciliationType != null && reconciliationType != ReconciliationType.NONE) {
                predicates.add(cb.equal(root.get("reconciliationType"), reconciliationType));
            }

            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
