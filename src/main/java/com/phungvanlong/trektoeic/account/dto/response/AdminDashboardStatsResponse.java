package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * High-level summary metrics response for Admin Dashboard.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDashboardStatsResponse {

    private long totalAccounts;
    private long totalStudents;
    private long totalTeachers;
    private long totalCourses;
    private long activeClasses;
    private long totalClasses;
    private long pendingEnrollments;
    private long paidEnrollments;
    private long expiredEnrollments;
    private BigDecimal totalRevenue;
    private BigDecimal paidEnrollmentValue;
    private long reconciledPaymentCount;
    private long totalVouchersUsed;
    private double classOccupancyRate;
    private long nearlyFullClassesCount;
    private List<AdminTargetScoreStatResponse> targetScoreStats;
}

