package com.phungvanlong.trektoeic.account.service;

import com.phungvanlong.trektoeic.account.dto.response.AdminClassCapacityResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminDashboardStatsResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminRecentEnrollmentResponse;

import java.util.List;

/**
 * Service interface for Admin Central Dashboard analytics and overview metrics.
 */
public interface AdminDashboardService {

    /**
     * Compute aggregated system KPI statistics (students, classes, enrollments, revenue).
     *
     * @return Aggregated statistics
     */
    AdminDashboardStatsResponse getDashboardStats();

    /**
     * Retrieve recent course enrollments and seat reservation requests.
     *
     * @return List of recent enrollments
     */
    List<AdminRecentEnrollmentResponse> getRecentEnrollments();

    /**
     * Retrieve active class capacities and seat occupancy rates for operations planning.
     *
     * @return List of class capacities
     */
    List<AdminClassCapacityResponse> getClassCapacities();
}

