package com.epam.gym.facade;

import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {
    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @Mock
    private TrainingService trainingService;

    private GymFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService);
    }

    @Test
    void delegatesProfileOperations() {
        final var trainee = new Trainee();
        final var trainer = new Trainer();
        when(traineeService.create(trainee)).thenReturn(trainee);
        when(trainerService.create(trainer)).thenReturn(trainer);
        when(traineeService.getProfile("trainee", "secret")).thenReturn(trainee);
        when(trainerService.getProfile("trainer", "secret")).thenReturn(trainer);
        when(traineeService.updateProfile("trainee", "secret", trainee)).thenReturn(trainee);
        when(trainerService.updateProfile("trainer", "secret", trainer)).thenReturn(trainer);

        assertEquals(trainee, facade.createTrainee(trainee));
        assertEquals(trainer, facade.createTrainer(trainer));
        assertEquals(trainee, facade.getTrainee("trainee", "secret"));
        assertEquals(trainer, facade.getTrainer("trainer", "secret"));
        assertEquals(trainee, facade.updateTrainee("trainee", "secret", trainee));
        assertEquals(trainer, facade.updateTrainer("trainer", "secret", trainer));

        facade.changeTraineePassword("trainee", "secret", "new-secret");
        facade.changeTrainerPassword("trainer", "secret", "new-secret");
        when(traineeService.toggleActivation("trainee", "secret")).thenReturn(false);
        when(trainerService.toggleActivation("trainer", "secret")).thenReturn(false);
        assertEquals(false, facade.toggleTraineeActivation("trainee", "secret"));
        assertEquals(false, facade.toggleTrainerActivation("trainer", "secret"));
        when(traineeService.deleteProfile("trainee", "secret")).thenReturn(true);
        assertTrue(facade.deleteTrainee("trainee", "secret"));

        verify(traineeService).changePassword("trainee", "secret", "new-secret");
        verify(trainerService).changePassword("trainer", "secret", "new-secret");
    }

    @Test
    void delegatesTrainingSearchAndCreation() {
        final var training = new Training();
        final var trainings = List.of(training);
        final var from = LocalDate.of(2026, 11, 1);
        final var to = LocalDate.of(2026, 11, 30);
        when(traineeService.getTrainings("trainee", "secret", from, to, "Coach", "Yoga"))
                .thenReturn(trainings);
        when(trainerService.getTrainings("trainer", "secret", from, to, "Member"))
                .thenReturn(trainings);
        when(trainingService.addTraining("trainee", "secret", training)).thenReturn(training);

        assertEquals(trainings,
                facade.getTraineeTrainings("trainee", "secret", from, to, "Coach", "Yoga"));
        assertEquals(trainings,
                facade.getTrainerTrainings("trainer", "secret", from, to, "Member"));
        assertEquals(training, facade.addTraining("trainee", "secret", training));
    }

    @Test
    void delegatesTrainerAssignmentOperations() {
        final var trainer = new Trainer();
        final var trainee = new Trainee();
        final var usernames = Set.of("trainer.one");
        when(traineeService.getUnassignedTrainers("trainee", "secret")).thenReturn(List.of(trainer));
        when(traineeService.updateTrainers("trainee", "secret", usernames)).thenReturn(trainee);

        assertEquals(List.of(trainer), facade.getUnassignedTrainers("trainee", "secret"));
        assertEquals(trainee, facade.updateTraineeTrainers("trainee", "secret", usernames));
    }
}
