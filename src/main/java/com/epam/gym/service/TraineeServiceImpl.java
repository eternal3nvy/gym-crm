package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.mapper.TraineeMapper;
import com.epam.gym.mapper.TrainerMapper;
import com.epam.gym.mapper.TrainingMapper;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.User;
import com.epam.gym.service.event.TraineeRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TraineeServiceImpl implements TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeServiceImpl.class);

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final ProfileCredentialGenerator credentialGenerator;
    private final TraineeMapper traineeMapper;
    private final TrainerMapper trainerMapper;
    private final TrainingMapper trainingMapper;
    private final ApplicationEventPublisher eventPublisher;

    public TraineeServiceImpl(final TraineeDao traineeDao, final TrainerDao trainerDao,
                              final ProfileCredentialGenerator credentialGenerator,
                              final TraineeMapper traineeMapper, final TrainerMapper trainerMapper,
                              final TrainingMapper trainingMapper,
                              final ApplicationEventPublisher eventPublisher) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.credentialGenerator = credentialGenerator;
        this.traineeMapper = traineeMapper;
        this.trainerMapper = trainerMapper;
        this.trainingMapper = trainingMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AuthDto.RegistrationResponse createTrainee(final TraineeDto.RegistrationRequest request) {
        validateRegistration(request);
        final var username = credentialGenerator.generateUsername(request.firstName(), request.lastName());
        ensureNoExistingRole(username);
        final var password = credentialGenerator.generatePassword();

        final var user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setUsername(username);
        user.setPassword(password);
        user.setActive(true);

        final var trainee = new Trainee();
        trainee.setUser(user);
        trainee.setDateOfBirth(toLocalDate(request.dateOfBirth()));
        trainee.setAddress(request.address());
        final var saved = traineeDao.save(trainee);
        log.info("Created trainee id={} username={}", saved.getId(), username);
        eventPublisher.publishEvent(new TraineeRegisteredEvent());
        return new AuthDto.RegistrationResponse(username, password);
    }

    @Override
    @Transactional(readOnly = true)
    public TraineeDto.ProfileResponse getTraineeProfile(final String username) {
        return traineeMapper.toProfileResponse(findTrainee(username));
    }

    @Override
    @Transactional
    public TraineeDto.UpdatedProfileResponse updateTraineeProfile(final TraineeDto.UpdateRequest request) {
        validateUpdate(request);
        final var trainee = findTrainee(request.username());
        traineeMapper.updateEntityFromDto(request, trainee);
        final var saved = traineeDao.save(trainee);
        log.info("Updated trainee profile username={}", request.username());
        return traineeMapper.toUpdatedProfileResponse(saved);
    }

    @Override
    @Transactional
    public void deleteTraineeProfile(final String username) {
        findTrainee(username);
        if (!traineeDao.deleteByUsername(username)) {
            throw new EntityNotFoundException("Trainee not found: " + username);
        }
        log.info("Deleted trainee profile username={}", username);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingDto.TraineeTrainingResponse> getTraineeTrainings(
            final String username, final LocalDate fromDate, final LocalDate toDate,
            final String trainerName, final String trainingType) {
        findTrainee(username);
        return trainingMapper.toTraineeTrainingResponseList(
                traineeDao.findTrainingsByUsername(username, fromDate, toDate, trainerName, trainingType));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerDto.Summary> getUnassignedTrainers(final String traineeUsername) {
        findTrainee(traineeUsername);
        return trainerMapper.toSummaryList(traineeDao.findUnassignedTrainers(traineeUsername));
    }

    @Override
    @Transactional
    public List<TrainerDto.Summary> updateTraineeTrainersList(
            final TraineeDto.UpdateTrainersListRequest request) {
        if (request == null || request.traineeUsername() == null || request.traineeUsername().isBlank()) {
            throw new IllegalArgumentException("Trainee username must not be blank");
        }
        if (request.trainers() == null || request.trainers().isEmpty()
                || request.trainers().stream().anyMatch(item ->
                item == null || item.trainerUsername() == null || item.trainerUsername().isBlank())) {
            throw new IllegalArgumentException("Trainer usernames must not be empty or blank");
        }

        final var trainerUsernames = request.trainers().stream()
                .map(TraineeDto.TrainerUsernameItem::trainerUsername)
                .collect(Collectors.toSet());
        final var trainee = findTrainee(request.traineeUsername());
        final List<Trainer> trainers = trainerDao.findByUsernames(trainerUsernames);
        if (trainers.size() != trainerUsernames.size()) {
            final Set<String> foundUsernames = trainers.stream()
                    .map(Trainer::getUsername)
                    .collect(Collectors.toSet());
            final var missing = new HashSet<>(trainerUsernames);
            missing.removeAll(foundUsernames);
            throw new EntityNotFoundException("Trainer(s) not found: " + missing);
        }

        for (final var current : new HashSet<>(trainee.getTrainers())) {
            trainee.removeTrainer(current);
        }
        trainers.forEach(trainee::addTrainer);
        final var saved = traineeDao.save(trainee);
        log.info("Updated trainee trainer assignments username={} trainerCount={}",
                request.traineeUsername(), trainers.size());
        return trainerMapper.toSummaryList(trainers);
    }

    private void validateRegistration(final TraineeDto.RegistrationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Trainee registration request must not be null");
        }
        ServiceValidation.requireText(request.firstName(), "Trainee first name");
        ServiceValidation.requireText(request.lastName(), "Trainee last name");
    }

    private void validateUpdate(final TraineeDto.UpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Trainee update request must not be null");
        }
        ServiceValidation.requireText(request.username(), "Trainee username");
        ServiceValidation.requireText(request.firstName(), "Trainee first name");
        ServiceValidation.requireText(request.lastName(), "Trainee last name");
        if (request.isActive() == null) {
            throw new IllegalArgumentException("Trainee activation state must not be null");
        }
    }

    private void ensureNoExistingRole(final String username) {
        if (traineeDao.findByUsername(username).isPresent() || trainerDao.findByUsername(username).isPresent()) {
            throw new IllegalStateException("A user with this username already has a role: " + username);
        }
    }

    private Trainee findTrainee(final String username) {
        return traineeDao.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + username));
    }

    private LocalDate toLocalDate(final java.util.Date date) {
        return date == null ? null : date.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }
}
