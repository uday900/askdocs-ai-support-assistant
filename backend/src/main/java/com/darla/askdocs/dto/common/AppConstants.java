package com.darla.askdocs.dto.common;

public class AppConstants {

    private AppConstants() {}

    public static final String    DEFAULT_PAGE_NUMBER = "1";
    public static final String    DEFAULT_PAGE_SIZE   = "10";
    public static final String    MAX_PAGE_SIZE       = "100";
    public static final String DEFAULT_SORT_BY     = "createdAt";
    public static final String DEFAULT_SORT_DIR    = "desc";

    public static final String REQUEST_ID = "requestId";

    // ── JWT / security ────────────────────────────────────────────────────────
    public static final String BEARER_PREFIX        = "Bearer ";
    public static final String AUTH_HEADER          = "Authorization";
}
