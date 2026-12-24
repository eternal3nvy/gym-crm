package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.model.TrainingType;
import com.epam.gym.service.event.TrainingCreatedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingServiceImpl(trainingDao, traineeDao, trainerDao, trainingTypeDao, eventPublisher);
    }

    @Test
    void addsTrainingFromRequestDtoAfterResolvingReferences() {
        final var trainee = new Trainee();
        trainee.setUsername("Jane.Doe");
        final var trainer = new Trainer();
        trainer.setUsername("Alex.Coach");
        trainer.setSpecialization(new TrainingType("Cardio"));
        final var type = new TrainingType("Cardio");
        when(traineeDao.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Alex.Coach")).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName("Cardio")).thenReturn(Optional.of(type));
        when(trainingDao.save(any(Training.class))).thenAnswer(invocation -> invocation.getArgument(0));
        final var request = new TrainingDto.AddRequest(
                "Jane.Doe", "Alex.Coach", "Morning Cardio",
                Date.from(LocalDate.of(2026, 11, 30).atStartOfDay(ZoneOffset.UTC).toInstant()), 45);

        service.addTraining(request);

        final var captor = ArgumentCaptor.forClass(Training.class);
        verify(trainingDao).save(captor.capture());
        final var saved = captor.getValue();
        assertEquals(trainee, saved.getTrainee());
        assertEquals(trainer, saved.getTrainer());
        assertEquals(type, saved.getTrainingType());
        assertEquals("Morning Cardio", saved.getTrainingName());
        assertEquals(LocalDate.of(2026, 11, 30), saved.getTrainingDate());
        verify(eventPublisher).publishEvent(new TrainingCreatedEvent());
        assertEquals(45, saved.getTrainingDuration());
    }

    @Test
    void rejectsMissingRequiredTrainingFields() {
        assertThrows(IllegalArgumentException.class, () -> service.addTraining(null));
        final var invalid = new TrainingDto.AddRequest(
                "Jane.Doe", "Alex.Coach", "Training", null, 0);
        assertThrows(IllegalArgumentException.class, () -> service.addTraining(invalid));
        verify(trainingDao, never()).save(any());
    }

    @Test
    void rejectsMissingProfiles() {
        when(traineeDao.findByUsername("missing")).thenReturn(Optional.empty());
        final var request = new TrainingDto.AddRequest(
                "missing", "Alex.Coach", "Morning Cardio",
                Date.from(LocalDate.of(2026, 11, 30).atStartOfDay(ZoneOffset.UTC).toInstant()), 45);

        assertThrows(EntityNotFoundException.class, () -> service.addTraining(request));
        verify(trainingDao, never()).save(any());
    }
}
