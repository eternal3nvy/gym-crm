package com.epam.gym.health;

import com.epam.gym.dao.TrainingTypeDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TrainingTypeCatalogHealthIndicator implements HealthIndicator {
    private final TrainingTypeDao trainingTypeDao;

    public TrainingTypeCatalogHealthIndicator(final TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }

    @Override
    public Health health() {
        try {
            final int count = trainingTypeDao.findAll().size();
            if (count == 0) {
                return Health.down().withDetail("reason", "Training type catalog is empty").build();
            }
            return Health.up().withDetail("trainingTypes", count).build();
        } catch (RuntimeException exception) {
            log.error("Training type catalog health check failed", exception);
            return Health.down(exception).build();
        }
    }
}
