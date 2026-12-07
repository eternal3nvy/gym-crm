package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dto.AuthDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.InvalidCredentialsException;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class AuthServiceImpl implements AuthService {
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;

    public AuthServiceImpl(final TraineeDao traineeDao, final TrainerDao trainerDao) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
    }

    @Override
    @Transactional(readOnly = true)
    public void login(final String username, final String password) {
        ServiceValidation.requireText(username, "Username");
        ServiceValidation.requireText(password, "Password");

        final var trainee = traineeDao.findByUsername(username);
        final var trainer = trainerDao.findByUsername(username);
        if (trainee.isPresent() && trainer.isPresent()) {
            throw new IllegalStateException("User has more than one profile: " + username);
        }
        final var user = trainee.map(Trainee::getUser)
                .or(() -> trainer.map(Trainer::getUser))
                .orElseThrow(InvalidCredentialsException::new);
        if (!user.isActive() || !Objects.equals(user.getPassword(), password)) {
            throw new InvalidCredentialsException();
        }
    }

    @Override
    @Transactional
    public void changePassword(final AuthDto.ChangeLoginRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Password change request must not be null");
        }
        ServiceValidation.requireText(request.username(), "Username");
        ServiceValidation.requireText(request.oldPassword(), "Old password");
        ServiceValidation.requireText(request.newPassword(), "New password");

        final var trainee = traineeDao.findByUsername(request.username());
        final var trainer = trainerDao.findByUsername(request.username());
        if (trainee.isPresent() && trainer.isPresent()) {
            throw new IllegalStateException("User has more than one profile: " + request.username());
        }
        if (trainee.isPresent()) {
            final var entity = trainee.get();
            if (!Objects.equals(entity.getUser().getPassword(), request.oldPassword())) {
                throw new InvalidCredentialsException();
            }
            entity.getUser().setPassword(request.newPassword());
            traineeDao.save(entity);
            return;
        }
        if (trainer.isPresent()) {
            final var entity = trainer.get();
            if (!Objects.equals(entity.getUser().getPassword(), request.oldPassword())) {
                throw new InvalidCredentialsException();
            }
            entity.getUser().setPassword(request.newPassword());
            trainerDao.save(entity);
            return;
        }
        throw new EntityNotFoundException("User not found: " + request.username());
    }

    @Override
    @Transactional
    public void setActivation(final AuthDto.ActivationRequest request) {
        if (request == null || request.isActive() == null) {
            throw new IllegalArgumentException("Activation request and activation state must not be null");
        }
        ServiceValidation.requireText(request.username(), "Username");

        final var trainee = traineeDao.findByUsername(request.username());
        final var trainer = trainerDao.findByUsername(request.username());
        if (trainee.isPresent() && trainer.isPresent()) {
            throw new IllegalStateException("User has more than one profile: " + request.username());
        }
        if (trainee.isPresent()) {
            final var entity = trainee.get();
            updateActivation(entity.getUser().isActive(), request.isActive(),
                    () -> entity.getUser().setActive(request.isActive()));
            traineeDao.save(entity);
            return;
        }
        if (trainer.isPresent()) {
            final var entity = trainer.get();
            updateActivation(entity.getUser().isActive(), request.isActive(),
                    () -> entity.getUser().setActive(request.isActive()));
            trainerDao.save(entity);
            return;
        }
        throw new EntityNotFoundException("User not found: " + request.username());
    }

    private void updateActivation(final boolean currentState, final boolean requestedState,
                                  final Runnable update) {
        if (currentState == requestedState) {
            throw new IllegalStateException("User is already in the requested activation state");
        }
        update.run();
    }
}
