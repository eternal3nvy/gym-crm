package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceImplTest {
    @Mock
    private TrainingDao trainingDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;

    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingServiceImpl(trainingDao, traineeDao, trainerDao, trainingTypeDao);
    }

    @Test
    void addsTrainingAfterAuthenticationAndResolvesReferences() {
        final var trainee = new Trainee();
        trainee.setUsername("Jane.Doe");
        final var trainer = new Trainer();
        trainer.setUsername("Alex.Coach");
        final var type = new TrainingType("Cardio");
        when(traineeDao.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Alex.Coach")).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName("Cardio")).thenReturn(Optional.of(type));
        when(trainingDao.save(any(Training.class))).thenAnswer(invocation -> {
            final var saved = invocation.<Training>getArgument(0);
            saved.setId(5L);
            return saved;
        });

        final var input = new Training();
        final var traineeReference = new Trainee();
        traineeReference.setUsername("Jane.Doe");
        final var trainerReference = new Trainer();
        trainerReference.setUsername("Alex.Coach");
        input.setTrainee(traineeReference);
        input.setTrainer(trainerReference);
        input.setTrainingType(new TrainingType("Cardio"));
        input.setTrainingName("Morning Cardio");
        input.setTrainingDate(LocalDate.of(2026, 11, 30));
        input.setTrainingDuration(45);

        final var created = service.addTraining("Jane.Doe", "password", input);

        assertEquals(5L, created.getId());
        assertEquals(trainee, created.getTrainee());
        assertEquals(trainer, created.getTrainer());
    }

    @Test
    void rejectsMissingRequiredTrainingFields() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addTraining("Jane.Doe", "password", null));
        verify(trainingDao, never()).save(any());

        assertThrows(IllegalArgumentException.class,
                () -> service.addTraining("Jane.Doe", "password", new Training()));
    }

    @Test
    void rejectsMissingProfiles() {
        when(traineeDao.findByUsername("missing")).thenReturn(Optional.empty());
        final var input = new Training();
        final var trainee = new Trainee();
        trainee.setUsername("missing");
        input.setTrainee(trainee);
        final var trainer = new Trainer();
        trainer.setUsername("Alex.Coach");
        input.setTrainer(trainer);
        input.setTrainingType(new TrainingType("Cardio"));
        input.setTrainingName("Morning Cardio");
        input.setTrainingDate(LocalDate.of(2026, 11, 30));
        input.setTrainingDuration(45);

        assertThrows(EntityNotFoundException.class, () -> service.addTraining("Jane.Doe", "password", input));
        verify(trainingDao, never()).save(any());
    }
}
