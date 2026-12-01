package com.epam.gym.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EntityNotFoundException extends RuntimeException{
    private static final Logger log = LoggerFactory.getLogger(EntityNotFoundException.class);

    public EntityNotFoundException(final String m) {
        super(m);
        log.error("Entity lookup failed: {}", m);
    }
}
