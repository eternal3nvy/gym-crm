package com.epam.gym.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Servlet filter responsible for two-level HTTP request/response logging and transaction tracing.
 * <p>
 * 1. Transaction level: Extracts an incoming {@code X-Transaction-Id} header or generates a new UUID,
 * storing it in SLF4J {@link org.slf4j.MDC} so all downstream logs share the same correlation ID.
 * <br>
 * 2. REST call level: Wraps the request and response streams to safely log the HTTP method, URI,
 * status code, execution duration, and masked payloads (hiding sensitive password fields).
 */
@Slf4j
@Component
public class RestLoggingFilter extends OncePerRequestFilter {

    public static final String TRANSACTION_ID_KEY = "transactionId";
    public static final String TRANSACTION_ID_HEADER = "X-Transaction-Id";
    private static final Pattern SENSITIVE_JSON_FIELD =
            Pattern.compile("(\"(?:oldPassword|newPassword|password)\"\\s*:\\s*\")(?:\\\\.|[^\"\\\\])*(\")",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE_QUERY_PARAMETER =
            Pattern.compile("(?i)(password|oldPassword|newPassword)=([^&]*)");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String transactionId = request.getHeader(TRANSACTION_ID_HEADER);
        if (transactionId == null || transactionId.isBlank()) {
            transactionId = UUID.randomUUID().toString();
        }

        String previousTransactionId = MDC.get(TRANSACTION_ID_KEY);
        MDC.put(TRANSACTION_ID_KEY, transactionId);
        response.setHeader(TRANSACTION_ID_HEADER, transactionId);

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, 10_240);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        long startTime = System.currentTimeMillis();
        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long durationMs = System.currentTimeMillis() - startTime;
            try {
                logRestCall(wrappedRequest, wrappedResponse, durationMs);
            } finally {
                try {
                    wrappedResponse.copyBodyToResponse();
                } finally {
                    if (previousTransactionId == null) {
                        MDC.remove(TRANSACTION_ID_KEY);
                    } else {
                        MDC.put(TRANSACTION_ID_KEY, previousTransactionId);
                    }
                }
            }
        }
    }

    private void logRestCall(ContentCachingRequestWrapper request,
                             ContentCachingResponseWrapper response,
                             long durationMs) {
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        String fullPath = (query != null) ? uri + "?" + maskSensitiveQuery(query) : uri;

        String requestBody = maskSensitiveJson(
                new String(request.getContentAsByteArray(), StandardCharsets.UTF_8)
        );
        String responseBody = maskSensitiveJson(
                new String(response.getContentAsByteArray(), StandardCharsets.UTF_8)
        );

        int status = response.getStatus();

        log.info("REST Call | {} {} | Status: {} | Duration: {}ms | RequestBody: {} | ResponseBody: {}",
                method,
                fullPath,
                status,
                durationMs,
                requestBody.isBlank() ? "<empty>" : requestBody,
                responseBody.isBlank() ? "<empty>" : responseBody
        );
    }

    private String maskSensitiveJson(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        return SENSITIVE_JSON_FIELD.matcher(body).replaceAll("$1***$2");
    }

    private String maskSensitiveQuery(String query) {
        return SENSITIVE_QUERY_PARAMETER.matcher(query).replaceAll("$1=***");
    }
}
