package com.darla.askdocs.dto.common;

import java.util.Arrays;
import java.util.stream.Stream;

public class ApiEndpoint {

    public static final String API = "/api";
    public static final String VERSION = "/v1";

    public static final String AUTH = API + VERSION + "/auth";
    public static final String LOGIN = "/login";
    public static final String SIGNUP = "/register";

    public static final String COMPANY = API + VERSION + "/company";
    public static final String DOCUMENT = API + VERSION + "/document";
    public static final String CHAT = API + VERSION + "/chat";
    public static final String CONVERSATION = "/conversation";
    public static final String SEND_MESSAGE = "/send-message";
    public static final String TEST_MESSAGE = "/test-message";

    public static final String[] SWAGGER_URLS = {
            "/v2/api-docs",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/swagger-resources",
            "/swagger-resources/**",
            "/configuration/ui",
            "/configuration/security",
            "/swagger-ui/**",
            "/webjars/**",
            "/swagger-ui.html",
            "/swagger-ui/index.html"
    };

    public static final String[] PUBLIC_URLS = Stream.of(
                    new String[]{AUTH + "/**" , CHAT + SEND_MESSAGE, "/widget.js", "/demo.html"},
                    SWAGGER_URLS
            ).flatMap(Arrays::stream)
            .toArray(String[]::new);
}
