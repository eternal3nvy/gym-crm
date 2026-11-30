package com.epam.gym.dao.jpa;

import com.epam.gym.dao.TrainingDao;
import com.epam.gym.model.Training;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class TrainingJpaDao extends AbstractJpaDao<Training> implements TrainingDao {
    public TrainingJpaDao() {
        super(Training.class);
    }

    @Override
    public List<Training> findAll() {
        return entityManager.createQuery("""
                        select training from Training training
                        join fetch training.trainee trainee
                        join fetch trainee.user
                        join fetch training.trainer trainer
                        join fetch trainer.user
                        join fetch trainer.specialization
                        join fetch training.trainingType
                        """, Training.class)
                .getResultList();
    }

    @Override
    public List<Training> findTraineeTrainings(final String username, final LocalDate fromDate,
                                                final LocalDate toDate, final String trainerName,
                                                final String trainingType) {
        return new TrainingSearch(entityManager)
                .forTrainee(username, fromDate, toDate, trainerName, trainingType);
    }

    @Override
    public List<Training> findTrainerTrainings(final String username, final LocalDate fromDate,
                                                final LocalDate toDate, final String traineeName) {
        return new TrainingSearch(entityManager)
                .forTrainer(username, fromDate, toDate, traineeName);
    }
}
