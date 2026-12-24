package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.mapper.TraineeMapper;
import com.epam.gym.mapper.TrainerMapper;
import com.epam.gym.mapper.TrainingMapper;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.model.User;
import com.epam.gym.service.event.TraineeRegisteredEvent;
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
class TraineeServiceImplTest {
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TraineeMapper traineeMapper;
    @Mock
    private TrainerMapper trainerMapper;
    @Mock
    private TrainingMapper trainingMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private TraineeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TraineeServiceImpl(traineeDao, trainerDao,
                new ProfileCredentialGenerator(traineeDao, trainerDao),
                traineeMapper, trainerMapper, trainingMapper, eventPublisher);
    }

    @Test
    void createGeneratesUsernameAndPasswordAndReturnsRegistrationDto() {
        when(traineeDao.findUsernamesStartingWith("John.Smith")).thenReturn(Set.of());
        when(trainerDao.findUsernamesStartingWith("John.Smith")).thenReturn(Set.of());
        when(traineeDao.save(any(Trainee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var response = service.createTrainee(new TraineeDto.RegistrationRequest(
                "John", "Smith", null, null));

        assertEquals("John.Smith", response.username());
        assertEquals(10, response.password().length());
        verify(traineeDao).save(any(Trainee.class));
        verify(eventPublisher).publishEvent(new TraineeRegisteredEvent());
    }

    @Test
    void createUsesAvailableSerialSuffix() {
        when(traineeDao.findUsernamesStartingWith("John.Smith"))
                .thenReturn(Set.of("John.Smith", "John.Smith1"));
        when(trainerDao.findUsernamesStartingWith("John.Smith")).thenReturn(Set.of());
        when(traineeDao.save(any(Trainee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var response = service.createTrainee(new TraineeDto.RegistrationRequest(
                "John", "Smith", null, null));

        assertEquals("John.Smith2", response.username());
    }

    @Test
    void updateUsesMapperAndReturnsUpdatedProfileDto() {
        final var existing = new Trainee();
        final var user = new User();
        user.setUsername("John.Smith");
        user.setPassword("existing12");
        existing.setUser(user);
        final var request = new TraineeDto.UpdateRequest(
                "John.Smith", "Jane", "Smith", null, "Updated address", true);
        final var response = new TraineeDto.UpdatedProfileResponse(
                "John.Smith", "Jane", "Smith", null, "Updated address", true, List.of());
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.save(existing)).thenReturn(existing);
        when(traineeMapper.toUpdatedProfileResponse(existing)).thenReturn(response);

        final var result = service.updateTraineeProfile(request);

        assertEquals("John.Smith", result.username());
        assertEquals("Jane", result.firstName());
        verify(traineeMapper).updateEntityFromDto(request, existing);
        verify(traineeMapper).toUpdatedProfileResponse(existing);
        assertEquals("existing12", existing.getUser().getPassword());
    }

    @Test
    void mapsProfileEntityToDto() {
        final var trainee = new Trainee();
        final var response = new TraineeDto.ProfileResponse(
                "John", "Smith", null, null, true, List.of());
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(traineeMapper.toProfileResponse(trainee)).thenReturn(response);

        assertEquals(response, service.getTraineeProfile("John.Smith"));
    }

    @Test
    void mapsTrainingSearchResultsToResponseDtos() {
        final var trainee = new Trainee();
        final var training = new Training();
        final var trainings = List.of(training);
        final var response = List.of(new TrainingDto.TraineeTrainingResponse(
                "Yoga", null, "Yoga", 45, "Alex Coach"));
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(traineeDao.findTrainingsByUsername(
                "John.Smith", null, null, null, null)).thenReturn(trainings);
        when(trainingMapper.toTraineeTrainingResponseList(trainings)).thenReturn(response);

        final var result = service.getTraineeTrainings("John.Smith", null, null, null, null);

        assertEquals("Yoga", result.getFirst().trainingName());
        verify(trainingMapper).toTraineeTrainingResponseList(trainings);
    }

    @Test
    void reportsMissingProfile() {
        when(traineeDao.findByUsername("missing")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.getTraineeProfile("missing"));
    }

    @Test
    void rejectsEmptyOrInvalidTrainerLists() {
        final var empty = new TraineeDto.UpdateTrainersListRequest("John.Smith", List.of());
        final var invalid = new TraineeDto.UpdateTrainersListRequest(
                "John.Smith", List.of(new TraineeDto.TrainerUsernameItem(" ")));
        assertThrows(IllegalArgumentException.class, () -> service.updateTraineeTrainersList(empty));
        assertThrows(IllegalArgumentException.class, () -> service.updateTraineeTrainersList(invalid));
        verify(trainerDao, never()).findByUsernames(any());
    }

    @Test
    void updateTrainerListReturnsSummaryDtos() {
        final var trainee = new Trainee();
        final var trainer = new Trainer();
        trainer.setUsername("Alex.Coach");
        final var trainers = List.of(trainer);
        final var response = List.of(new TrainerDto.Summary(
                "Alex.Coach", "Alex", "Coach", "Strength"));
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsernames(Set.of("Alex.Coach"))).thenReturn(trainers);
        when(traineeDao.save(trainee)).thenReturn(trainee);
        when(trainerMapper.toSummaryList(trainers)).thenReturn(response);

        assertEquals(response, service.updateTraineeTrainersList(new TraineeDto.UpdateTrainersListRequest(
                "John.Smith", List.of(new TraineeDto.TrainerUsernameItem("Alex.Coach")))));
    }

    @Test
    void deleteProfilePreservesHardDeleteBehavior() {
        final var existing = new Trainee();
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.deleteByUsername("John.Smith")).thenReturn(true);

        service.deleteTraineeProfile("John.Smith");

        verify(traineeDao).deleteByUsername("John.Smith");
    }

    @Test
    void rejectsBlankRegistrationNames() {
        assertThrows(IllegalArgumentException.class, () -> service.createTrainee(
                new TraineeDto.RegistrationRequest(" ", "Smith", null, null)));
        verify(traineeDao, never()).save(any());
    }
}
