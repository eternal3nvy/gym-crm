package com.epam.gym.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        String transactionId,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(MDC.get("transactionId"), status, error, message, Map.of(), Instant.now());
    }

    public static ErrorResponse withFieldErrors(int status, String error, String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(MDC.get("transactionId"), status, error, message, fieldErrors, Instant.now());
    }
}
