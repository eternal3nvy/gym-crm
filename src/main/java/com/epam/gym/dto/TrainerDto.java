package com.epam.gym.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class TrainerDto {
    private TrainerDto() {}

    public record RegistrationRequest(
            @NotBlank(message = "{validation.user.firstName.required}")
            String firstName,

            @NotBlank(message = "{validation.user.lastName.required}")
            String lastName,

            @NotBlank(message = "{validation.trainer.specialization.required}")
            String specialization
    ) {}

    public record UpdateRequest(
            String username,

            @NotBlank(message = "{validation.user.firstName.required}")
            String firstName,

            @NotBlank(message = "{validation.user.lastName.required}")
            String lastName,

            String specialization,

            @NotNull(message = "{validation.user.isActive.required}")
            Boolean isActive
    ) {}

    public record ProfileResponse(
            String firstName,
            String lastName,
            String specialization,
            Boolean isActive,
            List<TraineeDto.Summary> trainees
    ) {}

    public record UpdatedProfileResponse(
            String username,
            String firstName,
            String lastName,
            String specialization,
            Boolean isActive,
            List<TraineeDto.Summary> trainees
    ) {}

    public record Summary(
            String username,
            String firstName,
            String lastName,
            String specialization
    ) {}
}
