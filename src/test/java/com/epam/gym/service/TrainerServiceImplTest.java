package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.mapper.TrainerMapper;
import com.epam.gym.mapper.TrainingMapper;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.model.TrainingType;
import com.epam.gym.model.User;
import com.epam.gym.service.event.TrainerRegisteredEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceImplTest {
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private TrainingDao trainingDao;
    @Mock
    private TrainerMapper trainerMapper;
    @Mock
    private TrainingMapper trainingMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private TrainerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerServiceImpl(trainerDao, traineeDao, trainingTypeDao,
                new ProfileCredentialGenerator(traineeDao, trainerDao), trainingDao,
                trainerMapper, trainingMapper, eventPublisher);
    }

    @Test
    void createGeneratesUniqueCredentialsAndReturnsRegistrationDto() {
        when(trainingTypeDao.findByName("Strength")).thenReturn(Optional.of(new TrainingType("Strength")));
        when(trainerDao.findUsernamesStartingWith("Alex.River")).thenReturn(Set.of("Alex.River"));
        when(traineeDao.findUsernamesStartingWith("Alex.River")).thenReturn(Set.of());
        when(trainerDao.save(any(Trainer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var response = service.createTrainer(new TrainerDto.RegistrationRequest(
                "Alex", "River", "Strength"));

        assertEquals("Alex.River1", response.username());
        assertEquals(10, response.password().length());
        verify(trainerDao).save(any(Trainer.class));
        verify(eventPublisher).publishEvent(new TrainerRegisteredEvent());
    }

    @Test
    void updateUsesMapperAndReturnsUpdatedProfileWithoutChangingSpecialization() {
        final var trainer = new Trainer();
        final var user = new User();
        user.setUsername("Alex.River");
        user.setPassword("existing12");
        trainer.setUser(user);
        final var specialization = new TrainingType("Strength");
        trainer.setSpecialization(specialization);
        final var request = new TrainerDto.UpdateRequest(
                "Alex.River", "Alexander", "River", "Cardio", true);
        final var response = new TrainerDto.UpdatedProfileResponse(
                "Alex.River", "Alexander", "River", "Strength", true, List.of());
        when(trainerDao.findByUsername("Alex.River")).thenReturn(Optional.of(trainer));
        when(trainerDao.save(trainer)).thenReturn(trainer);
        when(trainerMapper.toUpdatedProfileResponse(trainer)).thenReturn(response);

        final var updated = service.updateTrainerProfile(request);

        assertEquals("Alex.River", updated.username());
        assertEquals("Strength", updated.specialization());
        assertEquals("existing12", trainer.getUser().getPassword());
        verify(trainerMapper).updateEntityFromDto(request, trainer);
    }

    @Test
    void rejectsBlankRequiredFieldsBeforeSaving() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createTrainer(new TrainerDto.RegistrationRequest("", "River", "Strength")));
        assertThrows(IllegalArgumentException.class,
                () -> service.createTrainer(new TrainerDto.RegistrationRequest("Alex", "River", " ")));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void reportsUnknownTrainingType() {
        when(trainingTypeDao.findByName("Unknown")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.createTrainer(
                new TrainerDto.RegistrationRequest("Alex", "River", "Unknown")));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void reportsMissingTrainerProfile() {
        when(trainerDao.findByUsername("missing")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.getTrainerProfile("missing"));
    }

    @Test
    void mapsTrainingSearchResultsToResponseDtos() {
        final var trainer = new Trainer();
        final var training = new Training();
        final var trainings = List.of(training);
        final var response = List.of(new TrainingDto.TrainerTrainingResponse(
                "Yoga", null, "Yoga", 45, "Jane Doe"));
        when(trainerDao.findByUsername("Alex.Coach")).thenReturn(Optional.of(trainer));
        when(trainingDao.findTrainerTrainings("Alex.Coach", null, null, null)).thenReturn(trainings);
        when(trainingMapper.toTrainerTrainingResponseList(trainings)).thenReturn(response);

        final var result = service.getTrainerTrainings("Alex.Coach", null, null, null);

        assertEquals("Jane Doe", result.getFirst().traineeName());
        verify(trainingMapper).toTrainerTrainingResponseList(trainings);
    }
}
