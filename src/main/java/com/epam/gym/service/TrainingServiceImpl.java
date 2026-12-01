package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrainingServiceImpl implements TrainingService {
    private static final Logger log = LoggerFactory.getLogger(TrainingServiceImpl.class);

    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final TrainingTypeDao trainingTypeDao;

    public TrainingServiceImpl(final TrainingDao trainingDao, final TraineeDao traineeDao,
                               final TrainerDao trainerDao, final TrainingTypeDao trainingTypeDao) {
        this.trainingDao = trainingDao;
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.trainingTypeDao = trainingTypeDao;
    }

    @Override
    @Transactional
    public Training addTraining(final String username, final String password, final Training training) {
        validateTraining(training);

        final var trainee = traineeDao.findByUsername(training.getTrainee().getUsername())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Trainee not found: " + training.getTrainee().getUsername()));
        final var trainer = trainerDao.findByUsername(training.getTrainer().getUsername())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Trainer not found: " + training.getTrainer().getUsername()));
        final var type = trainingTypeDao.findByName(training.getTrainingType().getName())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Training type not found: " + training.getTrainingType().getName()));
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(type);

        final var saved = trainingDao.save(training);
        log.info("Added training id={} trainee={} trainer={}", saved.getId(),
                trainee.getUsername(), trainer.getUsername());
        return saved;
    }

    private void validateTraining(final Training training) {
        if (training == null) {
            log.error("Invalid training: training is null");
            throw new IllegalArgumentException("Training must not be null");
        }
        ServiceValidation.requireText(
                training.getTrainee() == null ? null : training.getTrainee().getUsername(),
                "Training trainee username");
        ServiceValidation.requireText(
                training.getTrainer() == null ? null : training.getTrainer().getUsername(),
                "Training trainer username");
        ServiceValidation.requireText(
                training.getTrainingType() == null ? null : training.getTrainingType().getName(),
                "Training type");
        ServiceValidation.requireText(training.getTrainingName(), "Training name");
        ServiceValidation.requirePresent(training.getTrainingDate(), "Training date");
        if (training.getTrainingDuration() <= 0) {
            log.error("Invalid training field: training duration");
            throw new IllegalArgumentException("Training duration must be positive");
        }
    }
}
