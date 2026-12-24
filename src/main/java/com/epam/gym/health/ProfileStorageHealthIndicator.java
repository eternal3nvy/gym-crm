package com.epam.gym.health;

import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ProfileStorageHealthIndicator implements HealthIndicator {
    private final EntityManager entityManager;

    public ProfileStorageHealthIndicator(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Health health() {
        try {
            final long profiles = entityManager.createQuery("select count(u) from User u", Long.class)
                    .getSingleResult();
            return Health.up().withDetail("profiles", profiles).build();
        } catch (RuntimeException exception) {
            log.error("Profile storage health check failed", exception);
            return Health.down(exception).build();
        }
    }
}
