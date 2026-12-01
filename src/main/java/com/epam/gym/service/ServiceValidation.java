package com.epam.gym.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ServiceValidation {
    private static final Logger log = LoggerFactory.getLogger(ServiceValidation.class);

    private ServiceValidation() {
    }

    static void requireText(final String value, final String field) {
        if (value == null || value.isBlank()) {
            log.error("Invalid required field: {}", field);
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    static void requirePresent(final Object value, final String field) {
        if (value == null) {
            log.error("Missing required field: {}", field);
            throw new IllegalArgumentException(field + " must not be null");
        }
    }
}
