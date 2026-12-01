package com.epam.gym.dao.jpa;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class TraineeJpaDao extends AbstractJpaDao<Trainee> implements TraineeDao {
    public TraineeJpaDao() {
        super(Trainee.class);
    }

    @Override
    public Optional<Trainee> findByUsername(final String username) {
        return entityManager.createQuery("""
                        select distinct trainee from Trainee trainee
                        join fetch trainee.user
                        left join fetch trainee.trainers trainer
                        left join fetch trainer.user
                        left join fetch trainer.specialization
                        where trainee.user.username = :username
                        """, Trainee.class)
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<Trainee> findAll() {
        return entityManager.createQuery("""
                        select distinct trainee from Trainee trainee
                        join fetch trainee.user
                        left join fetch trainee.trainers trainer
                        left join fetch trainer.user
                        left join fetch trainer.specialization
                        """, Trainee.class)
                .getResultList();
    }

    @Override
    public boolean deleteById(final Long id) {
        final var trainee = entityManager.find(Trainee.class, id);
        if (trainee == null) {
            return false;
        }
        entityManager.remove(trainee);
        return true;
    }

    @Override
    public boolean deleteByUsername(final String username) {
        final var trainees = entityManager.createQuery("""
                        select trainee from Trainee trainee
                        join fetch trainee.user
                        where trainee.user.username = :username
                        """, Trainee.class)
                .setParameter("username", username)
                .getResultList();
        if (trainees.isEmpty()) {
            return false;
        }
        entityManager.remove(trainees.getFirst());
        return true;
    }

    @Override
    public Set<String> findUsernamesStartingWith(final String prefix) {
        return entityManager.createQuery("""
                        select trainee.user.username from Trainee trainee
                        where trainee.user.username like :prefix
                        """, String.class)
                .setParameter("prefix", prefix + "%")
                .getResultStream()
                .collect(Collectors.toSet());
    }

    @Override
    public List<Training> findTrainingsByUsername(final String username, final LocalDate fromDate,
                                                   final LocalDate toDate, final String trainerName,
                                                   final String trainingType) {
        return new TrainingSearch(entityManager)
                .forTrainee(username, fromDate, toDate, trainerName, trainingType);
    }

    @Override
    public List<Trainer> findUnassignedTrainers(final String traineeUsername) {
        final var builder = entityManager.getCriteriaBuilder();
        final var query = builder.createQuery(Trainer.class);
        final var trainer = query.from(Trainer.class);
        trainer.fetch("user");
        trainer.fetch("specialization");

        final Subquery<Long> assigned = query.subquery(Long.class);
        final var assignedTrainee = assigned.from(Trainee.class);
        final Join<Trainee, Trainer> assignedTrainer = assignedTrainee.join("trainers");
        assigned.select(assignedTrainer.get("id"));
        assigned.where(
                builder.equal(assignedTrainee.get("user").get("username"), traineeUsername),
                builder.equal(assignedTrainer.get("id"), trainer.get("id"))
        );

        final Subquery<Long> existingTrainee = query.subquery(Long.class);
        final var trainee = existingTrainee.from(Trainee.class);
        existingTrainee.select(trainee.get("id"));
        existingTrainee.where(builder.equal(trainee.get("user").get("username"), traineeUsername));

        query.select(trainer).distinct(true).where(
                builder.exists(existingTrainee),
                builder.not(builder.exists(assigned))
        );
        return entityManager.createQuery(query).getResultList();
    }
}
