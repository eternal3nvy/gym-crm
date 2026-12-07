package com.epam.gym.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Date;

public final class TrainingDto {
    private TrainingDto() {}

    public record AddRequest(
            @NotBlank(message = "{validation.user.username.required}")
            String traineeUsername,

            @NotBlank(message = "{validation.user.username.required}")
            String trainerUsername,

            @NotBlank(message = "{validation.training.name.required}")
            String trainingName,

            @NotNull(message = "{validation.training.date.required}")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date trainingDate,

            @NotNull(message = "{validation.training.duration.required}")
            @Positive(message = "{validation.training.duration.positive}")
            Integer trainingDuration
    ) {}

    public record TraineeTrainingResponse(
            String trainingName,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date trainingDate,
            String trainingType,
            Integer trainingDuration,
            String trainerName
    ) {}

    public record TrainerTrainingResponse(
            String trainingName,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date trainingDate,
            String trainingType,
            Integer trainingDuration,
            String traineeName
    ) {}

    public record TrainingTypeResponse(
            Long id,
            String trainingType
    ) {}
}
