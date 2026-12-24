package com.epam.gym.health;

import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.model.TrainingType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthIndicatorTest {
    @Test
    void trainingTypeCatalogIsDownWhenEmptyOrUnavailable() {
        TrainingTypeDao trainingTypeDao = mock(TrainingTypeDao.class);
        TrainingTypeCatalogHealthIndicator indicator = new TrainingTypeCatalogHealthIndicator(trainingTypeDao);

        when(trainingTypeDao.findAll()).thenReturn(List.of());
        assertThat(indicator.health().getStatus().getCode()).isEqualTo("DOWN");

        when(trainingTypeDao.findAll()).thenThrow(new IllegalStateException("database unavailable"));
        assertThat(indicator.health().getStatus().getCode()).isEqualTo("DOWN");
    }

    @Test
    void profileStorageIsUpWhenQueryableAndDownWhenUnavailable() {
        EntityManager entityManager = mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<Long> query = mock(TypedQuery.class);
        when(entityManager.createQuery("select count(u) from User u", Long.class)).thenReturn(query);
        ProfileStorageHealthIndicator indicator = new ProfileStorageHealthIndicator(entityManager);

        when(query.getSingleResult()).thenReturn(0L);
        assertThat(indicator.health().getStatus().getCode()).isEqualTo("UP");

        when(entityManager.createQuery("select count(u) from User u", Long.class))
                .thenThrow(new IllegalStateException("database unavailable"));
        assertThat(indicator.health().getStatus().getCode()).isEqualTo("DOWN");
    }

    @Test
    void trainingTypeCatalogIsUpWhenPopulated() {
        TrainingTypeDao trainingTypeDao = mock(TrainingTypeDao.class);
        when(trainingTypeDao.findAll()).thenReturn(List.of(new TrainingType()));

        assertThat(new TrainingTypeCatalogHealthIndicator(trainingTypeDao).health().getStatus().getCode())
                .isEqualTo("UP");
    }
}
