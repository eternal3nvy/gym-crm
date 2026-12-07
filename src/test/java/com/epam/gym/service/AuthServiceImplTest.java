package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dto.AuthDto;
import com.epam.gym.exception.InvalidCredentialsException;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(traineeDao, trainerDao);
    }

    @Test
    void changesPasswordOnlyAfterCheckingOldPassword() {
        final var trainee = trainee("Jane.Doe", "old-password", true);
        when(traineeDao.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Jane.Doe")).thenReturn(Optional.empty());

        service.changePassword(new AuthDto.ChangeLoginRequest("Jane.Doe", "old-password", "new-password"));

        assertEquals("new-password", trainee.getUser().getPassword());
        verify(traineeDao).save(trainee);
    }

    @Test
    void rejectsIncorrectOldPassword() {
        final var trainee = trainee("Jane.Doe", "actual-password", true);
        when(traineeDao.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Jane.Doe")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> service.changePassword(
                new AuthDto.ChangeLoginRequest("Jane.Doe", "wrong-password", "new-password")));
    }

    @Test
    void activationIsNonIdempotent() {
        final var trainee = trainee("Jane.Doe", "password", true);
        when(traineeDao.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Jane.Doe")).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.setActivation(
                new AuthDto.ActivationRequest("Jane.Doe", true)));
        service.setActivation(new AuthDto.ActivationRequest("Jane.Doe", false));

        assertEquals(false, trainee.getUser().isActive());
        verify(traineeDao).save(trainee);
    }

    private Trainee trainee(final String username, final String password, final boolean active) {
        final var user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setActive(active);
        final var trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }
}
