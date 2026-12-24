package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.mapper.TrainerMapper;
import com.epam.gym.mapper.TrainingMapper;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.TrainingType;
import com.epam.gym.model.User;
import com.epam.gym.service.event.TrainerRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TrainerServiceImpl implements TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerServiceImpl.class);

    private final TrainerDao trainerDao;
    private final TraineeDao traineeDao;
    private final TrainingTypeDao trainingTypeDao;
    private final ProfileCredentialGenerator credentialGenerator;
    private final TrainingDao trainingDao;
    private final TrainerMapper trainerMapper;
    private final TrainingMapper trainingMapper;
    private final ApplicationEventPublisher eventPublisher;

    public TrainerServiceImpl(final TrainerDao trainerDao, final TraineeDao traineeDao,
                              final TrainingTypeDao trainingTypeDao,
                              final ProfileCredentialGenerator credentialGenerator,
                              final TrainingDao trainingDao, final TrainerMapper trainerMapper,
                              final TrainingMapper trainingMapper,
                              final ApplicationEventPublisher eventPublisher) {
        this.trainerDao = trainerDao;
        this.traineeDao = traineeDao;
        this.trainingTypeDao = trainingTypeDao;
        this.credentialGenerator = credentialGenerator;
        this.trainingDao = trainingDao;
        this.trainerMapper = trainerMapper;
        this.trainingMapper = trainingMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AuthDto.RegistrationResponse createTrainer(final TrainerDto.RegistrationRequest request) {
        validateRegistration(request);
        final var specialization = findTrainingType(request.specialization());
        final var username = credentialGenerator.generateUsername(request.firstName(), request.lastName());
        ensureNoExistingRole(username);
        final var password = credentialGenerator.generatePassword();

        final var user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setUsername(username);
        user.setPassword(password);
        user.setActive(true);

        final var trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(specialization);
        final var saved = trainerDao.save(trainer);
        log.info("Created trainer id={} username={}", saved.getId(), username);
        eventPublisher.publishEvent(new TrainerRegisteredEvent());
        return new AuthDto.RegistrationResponse(username, password);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerDto.ProfileResponse getTrainerProfile(final String username) {
        return trainerMapper.toProfileResponse(findTrainer(username));
    }

    @Override
    @Transactional
    public TrainerDto.UpdatedProfileResponse updateTrainerProfile(final TrainerDto.UpdateRequest request) {
        validateUpdate(request);
        final var trainer = findTrainer(request.username());
        trainerMapper.updateEntityFromDto(request, trainer);
        final var saved = trainerDao.save(trainer);
        log.info("Updated trainer profile username={}", request.username());
        return trainerMapper.toUpdatedProfileResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingDto.TrainerTrainingResponse> getTrainerTrainings(
            final String username, final LocalDate fromDate, final LocalDate toDate, final String traineeName) {
        findTrainer(username);
        return trainingMapper.toTrainerTrainingResponseList(
                trainingDao.findTrainerTrainings(username, fromDate, toDate, traineeName));
    }

    private void validateRegistration(final TrainerDto.RegistrationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Trainer registration request must not be null");
        }
        ServiceValidation.requireText(request.firstName(), "Trainer first name");
        ServiceValidation.requireText(request.lastName(), "Trainer last name");
        ServiceValidation.requireText(request.specialization(), "Trainer specialization");
    }

    private void validateUpdate(final TrainerDto.UpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Trainer update request must not be null");
        }
        ServiceValidation.requireText(request.username(), "Trainer username");
        ServiceValidation.requireText(request.firstName(), "Trainer first name");
        ServiceValidation.requireText(request.lastName(), "Trainer last name");
        if (request.isActive() == null) {
            throw new IllegalArgumentException("Trainer activation state must not be null");
        }
    }

    private void ensureNoExistingRole(final String username) {
        if (trainerDao.findByUsername(username).isPresent() || traineeDao.findByUsername(username).isPresent()) {
            throw new IllegalStateException("A user with this username already has a role: " + username);
        }
    }

    private TrainingType findTrainingType(final String name) {
        return trainingTypeDao.findByName(name)
                .orElseThrow(() -> new EntityNotFoundException("Training type not found: " + name));
    }

    private Trainer findTrainer(final String username) {
        return trainerDao.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + username));
    }
}
