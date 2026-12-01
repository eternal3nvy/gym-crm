package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TraineeServiceImpl implements TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeServiceImpl.class);

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final ProfileCredentialGenerator credentialGenerator;

    public TraineeServiceImpl(final TraineeDao traineeDao, final TrainerDao trainerDao,
                              final ProfileCredentialGenerator credentialGenerator) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.credentialGenerator = credentialGenerator;
    }

    @Override
    @Transactional
    public Trainee create(final Trainee trainee) {
        validateProfile(trainee);
        trainee.setUsername(credentialGenerator.generateUsername(
                trainee.getFirstName(), trainee.getLastName()));
        trainee.setPassword(credentialGenerator.generatePassword());
        trainee.setActive(true);
        final var saved = traineeDao.save(trainee);
        log.info("Created trainee id={} username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    @Override
    public Trainee getProfile(final String username, final String password) {
        return findTrainee(username);
    }

    @Override
    @Transactional
    public void changePassword(final String username, final String password, final String newPassword) {
        final var trainee = findTrainee(username);
        ServiceValidation.requireText(newPassword, "New password");
        trainee.getUser().setPassword(newPassword);
        traineeDao.save(trainee);
        log.info("Changed trainee password username={}", username);
    }

    @Override
    @Transactional
    public Trainee updateProfile(final String username, final String password, final Trainee changes) {
        validateProfile(changes);
        final var trainee = findTrainee(username);
        trainee.getUser().setFirstName(changes.getFirstName());
        trainee.getUser().setLastName(changes.getLastName());
        trainee.setDateOfBirth(changes.getDateOfBirth());
        trainee.setAddress(changes.getAddress());
        final var saved = traineeDao.save(trainee);
        log.info("Updated trainee profile username={}", username);
        return saved;
    }

    @Override
    @Transactional
    public boolean toggleActivation(final String username, final String password) {
        final var trainee = findTrainee(username);
        trainee.getUser().setActive(!trainee.getUser().isActive());
        traineeDao.save(trainee);
        log.info("Toggled trainee activation username={} active={}", username,
                trainee.getUser().isActive());
        return trainee.getUser().isActive();
    }

    @Override
    @Transactional
    public boolean deleteProfile(final String username, final String password) {
        findTrainee(username);
        final var deleted = traineeDao.deleteByUsername(username);
        if (!deleted) {
            throw new EntityNotFoundException("Trainee not found: " + username);
        }
        log.info("Deleted trainee profile username={}", username);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(final String username, final String password,
                                       final LocalDate fromDate, final LocalDate toDate,
                                       final String trainerName, final String trainingType) {
        findTrainee(username);
        return traineeDao.findTrainingsByUsername(username, fromDate, toDate, trainerName, trainingType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(final String username, final String password) {
        findTrainee(username);
        return traineeDao.findUnassignedTrainers(username);
    }

    @Override
    @Transactional
    public Trainee updateTrainers(final String username, final String password,
                                 final Set<String> trainerUsernames) {
        final var trainee = findTrainee(username);
        if (trainerUsernames == null || trainerUsernames.stream().anyMatch(value -> value == null || value.isBlank())) {
            log.error("Invalid trainer username list for trainee username={}", username);
            throw new IllegalArgumentException("Trainer usernames must not be null or blank");
        }
        final List<Trainer> trainers = trainerDao.findByUsernames(trainerUsernames);
        if (trainers.size() != trainerUsernames.size()) {
            final Set<String> foundUsernames = trainers.stream()
                    .map(Trainer::getUsername)
                    .collect(java.util.stream.Collectors.toSet());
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
                username, trainers.size());
        return saved;
    }

    private void validateProfile(final Trainee trainee) {
        if (trainee == null) {
            log.error("Invalid trainee profile: profile is null");
            throw new IllegalArgumentException("Trainee must not be null");
        }
        ServiceValidation.requireText(trainee.getFirstName(), "Trainee first name");
        ServiceValidation.requireText(trainee.getLastName(), "Trainee last name");
    }

    private Trainee findTrainee(final String username) {
        return traineeDao.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + username));
    }
}
