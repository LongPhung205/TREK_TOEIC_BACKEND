package com.phungvanlong.trektoeic.common.constant;

/**
 * Common pagination defaults, limits, and sorting constants across TREK_TOEIC.
 */
public final class PaginationConstants {

    private PaginationConstants() {
        // Prevent instantiation
    }

    public static final String DEFAULT_PAGE_NUMBER = "0";
    public static final int DEFAULT_PAGE_NUMBER_INT = 0;

    public static final String DEFAULT_PAGE_SIZE = "15";
    public static final int DEFAULT_PAGE_SIZE_INT = 15;

    public static final String DEFAULT_PAGE_SIZE_ADMIN = "20";
    public static final int DEFAULT_PAGE_SIZE_ADMIN_INT = 20;

    public static final int MAX_PAGE_SIZE = 100;

    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIRECTION = "DESC";
}

