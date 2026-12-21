package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Training;
import com.epam.gym.service.event.TrainingCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;

@Service
public class TrainingServiceImpl implements TrainingService {
    private static final Logger log = LoggerFactory.getLogger(TrainingServiceImpl.class);

    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final TrainingTypeDao trainingTypeDao;
    private final ApplicationEventPublisher eventPublisher;

    public TrainingServiceImpl(final TrainingDao trainingDao, final TraineeDao traineeDao,
                               final TrainerDao trainerDao, final TrainingTypeDao trainingTypeDao,
                               final ApplicationEventPublisher eventPublisher) {
        this.trainingDao = trainingDao;
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.trainingTypeDao = trainingTypeDao;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public void addTraining(final TrainingDto.AddRequest request) {
        validateTraining(request);
        final var trainee = traineeDao.findByUsername(request.traineeUsername())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Trainee not found: " + request.traineeUsername()));
        final var trainer = trainerDao.findByUsername(request.trainerUsername())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Trainer not found: " + request.trainerUsername()));
        final var type = trainingTypeDao.findByName(trainer.getSpecialization().getName())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Training type not found: " + trainer.getSpecialization().getName()));
        final var training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(type);
        training.setTrainingName(request.trainingName());
        training.setTrainingDate(request.trainingDate().toInstant().atZone(ZoneOffset.UTC).toLocalDate());
        training.setTrainingDuration(request.trainingDuration());

        final var saved = trainingDao.save(training);
        log.info("Added training id={} trainee={} trainer={}", saved.getId(),
                trainee.getUsername(), trainer.getUsername());
        eventPublisher.publishEvent(new TrainingCreatedEvent());
    }

    private void validateTraining(final TrainingDto.AddRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Training request must not be null");
        }
        ServiceValidation.requireText(request.traineeUsername(), "Training trainee username");
        ServiceValidation.requireText(request.trainerUsername(), "Training trainer username");
        ServiceValidation.requireText(request.trainingName(), "Training name");
        ServiceValidation.requirePresent(request.trainingDate(), "Training date");
        if (request.trainingDuration() == null || request.trainingDuration() <= 0) {
            throw new IllegalArgumentException("Training duration must be positive");
        }
    }
}
