package com.phungvanlong.trektoeic.attendance.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttendanceRecordSpecificationTest {

    @Mock
    private Root<AttendanceRecord> root;

    @Mock
    private CriteriaQuery<?> query;

    @Mock
    private CriteriaBuilder cb;

    @Mock
    private Predicate predicate;

    @Mock
    private Path<Object> path;

    @Mock
    @SuppressWarnings("rawtypes")
    private Fetch fetchMock;

    @BeforeEach
    void setUp() {
        doReturn(fetchMock).when(root).fetch(anyString(), any(JoinType.class));
        doReturn(fetchMock).when(fetchMock).fetch(anyString(), any(JoinType.class));
        when(root.get(anyString())).thenReturn(path);
        when(path.get(anyString())).thenReturn(path);
        when(cb.equal(any(), any())).thenReturn(predicate);
        when(cb.greaterThanOrEqualTo(any(), any(LocalDateTime.class))).thenReturn(predicate);
        when(cb.lessThanOrEqualTo(any(), any(LocalDateTime.class))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        when(cb.conjunction()).thenReturn(predicate);
    }

    @Test
    void testFilter_WhenAllParamsNull_ReturnsConjunction() {
        // Arrange
        Specification<AttendanceRecord> spec = AttendanceRecordSpecification.filter(null, null, null, null, null);
        doReturn(Long.class).when(query).getResultType();

        // Act
        Predicate result = spec.toPredicate(root, query, cb);

        // Assert
        assertNotNull(result);
        verify(cb).conjunction();
        verify(cb, never()).and(any(Predicate[].class));
    }

    @Test
    void testFilter_WhenCountQuery_SkipsFetchJoins() {
        // Arrange
        Specification<AttendanceRecord> spec = AttendanceRecordSpecification.filter(1L, null, null, null, null);
        doReturn(Long.class).when(query).getResultType();

        // Act
        Predicate result = spec.toPredicate(root, query, cb);

        // Assert
        assertNotNull(result);
        verify(root, never()).fetch(anyString(), any(JoinType.class));
        verify(cb).and(any(Predicate[].class));
    }

    @Test
    void testFilter_WhenDataQueryWithAllParams_AddsAllPredicatesAndFetches() {
        // Arrange
        Long campusId = 1L;
        Long teacherId = 2L;
        AttendanceRecordStatus status = AttendanceRecordStatus.VALID;
        LocalDateTime fromTime = LocalDateTime.of(2026, 11, 20, 8, 0);
        LocalDateTime toTime = LocalDateTime.of(2026, 11, 20, 18, 0);

        Specification<AttendanceRecord> spec = AttendanceRecordSpecification.filter(
                campusId, teacherId, status, fromTime, toTime
        );

        doReturn(AttendanceRecord.class).when(query).getResultType();

        // Act
        Predicate result = spec.toPredicate(root, query, cb);

        // Assert
        assertNotNull(result);
        verify(root).fetch("shift", JoinType.LEFT);
        verify(root).fetch("teacher", JoinType.LEFT);
        verify(fetchMock).fetch("userProfile", JoinType.LEFT);
        verify(root).fetch("campus", JoinType.LEFT);
        verify(root).fetch("checkInCredential", JoinType.LEFT);
        verify(root).fetch("checkOutCredential", JoinType.LEFT);
        verify(cb).and(any(Predicate[].class));
    }
}
