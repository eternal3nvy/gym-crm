package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    private TrainerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerServiceImpl(
                trainerDao,
                trainingTypeDao,
                new ProfileCredentialGenerator(traineeDao, trainerDao),
                trainingDao);
    }

    @Test
    void createGeneratesUniqueCredentialsAndUpdatePreservesThem() {
        final var specialization = new TrainingType("Strength");
        when(trainingTypeDao.findByName("Strength")).thenReturn(Optional.of(specialization));
        when(trainerDao.findUsernamesStartingWith("Alex.River"))
                .thenReturn(Set.of("Alex.River"));
        when(traineeDao.findUsernamesStartingWith("Alex.River")).thenReturn(Set.of());
        when(trainerDao.save(any(Trainer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var trainer = new Trainer();
        trainer.setFirstName("Alex");
        trainer.setLastName("River");
        trainer.setSpecialization(specialization);
        final var created = service.create(trainer);
        assertEquals("Alex.River1", created.getUsername());
        assertEquals(10, created.getPassword().length());
        assertTrue(created.isActive());

        final var existing = new Trainer();
        existing.setId(3L);
        existing.setFirstName("Alex");
        existing.setLastName("River");
        existing.setUsername(created.getUsername());
        existing.setPassword(created.getPassword());
        existing.setSpecialization(specialization);
        when(trainerDao.findByUsername(created.getUsername())).thenReturn(Optional.of(existing));
        when(trainerDao.save(any(Trainer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var changes = new Trainer();
        changes.setFirstName("Alexander");
        changes.setLastName("River");
        changes.setSpecialization(specialization);
        final var updated = service.updateProfile(created.getUsername(), created.getPassword(), changes);
        assertEquals(created.getUsername(), updated.getUsername());
        assertEquals(created.getPassword(), updated.getPassword());
        assertEquals("Alexander", updated.getFirstName());
    }

    @Test
    void rejectsBlankRequiredFieldsBeforeSaving() {
        final var blank = new Trainer();
        blank.setFirstName("");
        blank.setLastName("River");
        blank.setSpecialization(new TrainingType("Strength"));
        assertThrows(IllegalArgumentException.class, () -> service.create(blank));

        final var missingSpecialization = new Trainer();
        missingSpecialization.setFirstName("Alex");
        missingSpecialization.setLastName("River");
        assertThrows(IllegalArgumentException.class, () -> service.create(missingSpecialization));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void reportsUnknownTrainingType() {
        final var trainer = new Trainer();
        trainer.setFirstName("Alex");
        trainer.setLastName("River");
        trainer.setSpecialization(new TrainingType("Unknown"));
        when(trainingTypeDao.findByName("Unknown")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(trainer));
        verify(trainerDao, never()).save(any());
    }
}
