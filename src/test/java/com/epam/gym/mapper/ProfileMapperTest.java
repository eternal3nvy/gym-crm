package com.epam.gym.mapper;

import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.TrainingType;
import com.epam.gym.model.User;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileMapperTest {
    private final TraineeMapper traineeMapper = Mappers.getMapper(TraineeMapper.class);
    private final TrainerMapper trainerMapper = Mappers.getMapper(TrainerMapper.class);

    @Test
    void traineeUpdateCannotChangeUsername() {
        final var trainee = new Trainee();
        final var user = new User();
        user.setUsername("original.username");
        trainee.setUser(user);
        final var dateOfBirth = Date.from(
                LocalDate.of(1990, 4, 3).atStartOfDay(ZoneOffset.UTC).toInstant());

        traineeMapper.updateEntityFromDto(new TraineeDto.UpdateRequest(
                "changed.username", "First", "Last", dateOfBirth, "Address", true), trainee);

        assertEquals("original.username", trainee.getUsername());
        assertEquals(LocalDate.of(1990, 4, 3), trainee.getDateOfBirth());
        assertEquals(true, trainee.getUser().isActive());
    }

    @Test
    void trainerUpdateCannotChangeUsernameOrSpecialization() {
        final var trainer = new Trainer();
        final var user = new User();
        user.setUsername("original.username");
        trainer.setUser(user);
        trainer.setSpecialization(new TrainingType("Strength"));

        trainerMapper.updateEntityFromDto(new TrainerDto.UpdateRequest(
                "changed.username", "First", "Last", "Cardio", false), trainer);

        assertEquals("original.username", trainer.getUsername());
        assertEquals("Strength", trainer.getSpecialization().getName());
        assertEquals(false, trainer.getUser().isActive());
    }
}
