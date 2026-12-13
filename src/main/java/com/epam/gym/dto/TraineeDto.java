package com.epam.gym.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.util.Date;
import java.util.List;

public final class TraineeDto {
    private TraineeDto() {}

    public record RegistrationRequest(
            @NotBlank(message = "{validation.user.firstName.required}")
            String firstName,

            @NotBlank(message = "{validation.user.lastName.required}")
            String lastName,

            @Past(message = "{validation.trainee.dob.past}")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date dateOfBirth,

            String address
    ) {}

    public record UpdateRequest(
            @NotBlank(message = "{validation.user.username.required}")
            String username,

            @NotBlank(message = "{validation.user.firstName.required}")
            String firstName,

            @NotBlank(message = "{validation.user.lastName.required}")
            String lastName,

            @Past(message = "{validation.trainee.dob.past}")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date dateOfBirth,

            String address,

            @NotNull(message = "{validation.user.isActive.required}")
            Boolean isActive
    ) {}

    public record ProfileResponse(
            String firstName,
            String lastName,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date dateOfBirth,
            String address,
            Boolean isActive,
            List<TrainerDto.Summary> trainers
    ) {}

    public record UpdatedProfileResponse(
            String username,
            String firstName,
            String lastName,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
            Date dateOfBirth,
            String address,
            Boolean isActive,
            List<TrainerDto.Summary> trainers
    ) {}

    public record UpdateTrainersListRequest(
            @NotBlank(message = "{validation.user.username.required}")
            String traineeUsername,

            @NotEmpty(message = "{validation.trainee.trainersList.empty}")
            List<@Valid TrainerUsernameItem> trainers
    ) {}

    public record TrainerUsernameItem(
            @NotBlank(message = "{validation.user.username.required}")
            String trainerUsername
    ) {}

    public record Summary(
            String username,
            String firstName,
            String lastName
    ) {}
}
