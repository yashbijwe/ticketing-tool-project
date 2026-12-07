package com.sumpositive.common.constants;

public final class AppConstants {

    private AppConstants() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static final String API_V1_PREFIX = "/api/v1";

    public static final String DEFAULT_TICKET_PREFIX = "TKT";
    public static final String DEFAULT_SUPPORT_PREFIX = "REQ";
    public static final String DEFAULT_TIMEZONE = "Asia/Kolkata";
    public static final String DEFAULT_DATE_FORMAT = "dd MMM yyyy";

    public static final int DEFAULT_MAX_ATTACHMENT_MB = 25;
    public static final long MAX_ATTACHMENT_BYTES = 25L * 1024 * 1024;
    public static final int PROJECT_KEY_MIN_LENGTH = 2;
    public static final int PROJECT_KEY_MAX_LENGTH = 6;
    public static final String PROJECT_KEY_REGEX = "^[A-Z0-9]{2,6}$";

    public static final int DEFAULT_PAGE_NUMBER = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIRECTION = "DESC";

    public static final int INVITATION_EXPIRY_HOURS = 72;
    public static final int IT_SUPPORT_SLA_RESPONSE_HOURS = 4;

    public static final String SYSTEM_ACTOR = "SYSTEM";
}