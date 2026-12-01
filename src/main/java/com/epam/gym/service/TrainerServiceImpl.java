package com.epam.gym.service;

import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TrainerServiceImpl implements TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerServiceImpl.class);

    private final TrainerDao trainerDao;
    private final TrainingTypeDao trainingTypeDao;
    private final ProfileCredentialGenerator credentialGenerator;
    private final TrainingDao trainingDao;

    public TrainerServiceImpl(final TrainerDao trainerDao, final TrainingTypeDao trainingTypeDao,
                              final ProfileCredentialGenerator credentialGenerator,
                              final TrainingDao trainingDao) {
        this.trainerDao = trainerDao;
        this.trainingTypeDao = trainingTypeDao;
        this.credentialGenerator = credentialGenerator;
        this.trainingDao = trainingDao;
    }

    @Override
    @Transactional
    public Trainer create(final Trainer trainer) {
        validateProfile(trainer);
        final var specialization = trainingTypeDao.findByName(trainer.getSpecialization().getName())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Training type not found: " + trainer.getSpecialization().getName()));
        trainer.setSpecialization(specialization);
        trainer.setUsername(credentialGenerator.generateUsername(
                trainer.getFirstName(), trainer.getLastName()));
        trainer.setPassword(credentialGenerator.generatePassword());
        trainer.setActive(true);
        final var saved = trainerDao.save(trainer);
        log.info("Created trainer id={} username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    @Override
    public Trainer getProfile(final String username, final String password) {
        return findTrainer(username);
    }

    @Override
    @Transactional
    public void changePassword(final String username, final String password, final String newPassword) {
        final var trainer = findTrainer(username);
        ServiceValidation.requireText(newPassword, "New password");
        trainer.getUser().setPassword(newPassword);
        trainerDao.save(trainer);
        log.info("Changed trainer password username={}", username);
    }

    @Override
    @Transactional
    public Trainer updateProfile(final String username, final String password, final Trainer changes) {
        validateProfile(changes);
        final var trainer = findTrainer(username);
        final var specialization = trainingTypeDao.findByName(changes.getSpecialization().getName())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Training type not found: " + changes.getSpecialization().getName()));
        trainer.getUser().setFirstName(changes.getFirstName());
        trainer.getUser().setLastName(changes.getLastName());
        trainer.setSpecialization(specialization);
        final var saved = trainerDao.save(trainer);
        log.info("Updated trainer profile username={}", username);
        return saved;
    }

    @Override
    @Transactional
    public boolean toggleActivation(final String username, final String password) {
        final var trainer = findTrainer(username);
        trainer.getUser().setActive(!trainer.getUser().isActive());
        trainerDao.save(trainer);
        log.info("Toggled trainer activation username={} active={}", username, trainer.getUser().isActive());
        return trainer.getUser().isActive();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainings(final String username, final String password,
                                       final LocalDate fromDate, final LocalDate toDate,
                                       final String traineeName) {
        findTrainer(username);
        return trainingDao.findTrainerTrainings(username, fromDate, toDate, traineeName);
    }

    private void validateProfile(final Trainer trainer) {
        if (trainer == null) {
            log.error("Invalid trainer profile: profile is null");
            throw new IllegalArgumentException("Trainer must not be null");
        }
        ServiceValidation.requireText(trainer.getFirstName(), "Trainer first name");
        ServiceValidation.requireText(trainer.getLastName(), "Trainer last name");
        ServiceValidation.requireText(
                trainer.getSpecialization() == null ? null : trainer.getSpecialization().getName(),
                "Trainer specialization");
    }

    private Trainer findTrainer(final String username) {
        return trainerDao.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + username));
    }
}
