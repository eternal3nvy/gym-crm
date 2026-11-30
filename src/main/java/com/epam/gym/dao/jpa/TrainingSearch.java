package com.epam.gym.dao.jpa;

import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.time.LocalDate;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

final class TrainingSearch {
    private final EntityManager entityManager;

    TrainingSearch(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    List<Training> forTrainee(final String username, final LocalDate fromDate, final LocalDate toDate,
                              final String trainerName, final String trainingType) {
        final var builder = entityManager.getCriteriaBuilder();
        final var query = builder.createQuery(Training.class);
        final Root<Training> training = query.from(Training.class);
        final Join<Training, Trainee> trainee = training.join("trainee");
        final Join<Trainee, com.epam.gym.model.User> traineeUser = trainee.join("user");
        final Join<Training, Trainer> trainer = training.join("trainer");
        final Join<Trainer, com.epam.gym.model.User> trainerUser = trainer.join("user");
        final var trainingTypeJoin = training.join("trainingType");
        fetchForResults(training);

        final List<Predicate> filters = new ArrayList<>();
        filters.add(builder.equal(traineeUser.get("username"), username));
        if (fromDate != null) {
            filters.add(builder.greaterThanOrEqualTo(training.get("trainingDate"), fromDate));
        }
        if (toDate != null) {
            filters.add(builder.lessThanOrEqualTo(training.get("trainingDate"), toDate));
        }
        addNameFilter(builder, filters, trainerName, trainerUser);
        if (hasText(trainingType)) {
            filters.add(builder.equal(builder.lower(trainingTypeJoin.get("name")),
                    trainingType.trim().toLowerCase(Locale.ROOT)));
        }

        query.select(training).distinct(true).where(filters.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getResultList();
    }

    List<Training> forTrainer(final String username, final LocalDate fromDate, final LocalDate toDate,
                              final String traineeName) {
        final var builder = entityManager.getCriteriaBuilder();
        final var query = builder.createQuery(Training.class);
        final Root<Training> training = query.from(Training.class);
        final Join<Training, Trainer> trainer = training.join("trainer");
        final Join<Trainer, com.epam.gym.model.User> trainerUser = trainer.join("user");
        final Join<Training, Trainee> trainee = training.join("trainee");
        final Join<Trainee, com.epam.gym.model.User> traineeUser = trainee.join("user");
        fetchForResults(training);

        final List<Predicate> filters = new ArrayList<>();
        filters.add(builder.equal(trainerUser.get("username"), username));
        if (fromDate != null) {
            filters.add(builder.greaterThanOrEqualTo(training.get("trainingDate"), fromDate));
        }
        if (toDate != null) {
            filters.add(builder.lessThanOrEqualTo(training.get("trainingDate"), toDate));
        }
        addNameFilter(builder, filters, traineeName, traineeUser);

        query.select(training).distinct(true).where(filters.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getResultList();
    }

    private void fetchForResults(final Root<Training> training) {
        training.fetch("trainee", JoinType.INNER).fetch("user", JoinType.INNER);
        final var trainer = training.fetch("trainer", JoinType.INNER);
        trainer.fetch("user", JoinType.INNER);
        trainer.fetch("specialization", JoinType.INNER);
        training.fetch("trainingType", JoinType.INNER);
    }

    private void addNameFilter(final jakarta.persistence.criteria.CriteriaBuilder builder,
                               final List<Predicate> filters, final String name,
                               final Join<?, com.epam.gym.model.User> user) {
        if (hasText(name)) {
            final var fullName = builder.concat(
                    builder.concat(builder.trim(user.get("firstName")), " "),
                    builder.trim(user.get("lastName")));
            final var pattern = "%" + escapeLikePattern(name.trim().toLowerCase(Locale.ROOT)) + "%";
            filters.add(builder.like(builder.lower(fullName), pattern, '\\'));
        }
    }

    private String escapeLikePattern(final String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private boolean hasText(final String value) {
        return value != null && !value.isBlank();
    }
}
