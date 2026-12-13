package com.epam.gym.controller;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TraineeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/trainees")
@RequiredArgsConstructor
@Tag(name = "Trainee Management", description = "Endpoints for trainee registration, profile management, and trainings")
public class TraineeController {

    private final TraineeService traineeService;
    private final AuthService authService;

    @PostMapping
    @Operation(summary = "Register a new trainee", description = "Creates a trainee profile and returns generated credentials")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee successfully registered"),
            @ApiResponse(responseCode = "400", description = "Invalid input data or user already exists as a trainer")
    })
    public ResponseEntity<AuthDto.RegistrationResponse> registerTrainee(
            @Valid @RequestBody TraineeDto.RegistrationRequest request) {

        log.info("POST /api/trainees - Registering trainee: {} {}", request.firstName(), request.lastName());
        AuthDto.RegistrationResponse response = traineeService.createTrainee(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get trainee profile", description = "Retrieves trainee profile details and assigned trainers list")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile retrieved"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<TraineeDto.ProfileResponse> getTraineeProfile(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username) {

        log.info("GET /api/trainees/{} - Fetching trainee profile", username);
        return ResponseEntity.ok(traineeService.getTraineeProfile(username));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update trainee profile", description = "Updates trainee profile fields; username cannot be changed")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<TraineeDto.UpdatedProfileResponse> updateTraineeProfile(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,
            @Valid @RequestBody TraineeDto.UpdateRequest request) {

        log.info("PUT /api/trainees/{} - Updating trainee profile", username);
        TraineeDto.UpdateRequest normalizedRequest = new TraineeDto.UpdateRequest(
                username,
                request.firstName(),
                request.lastName(),
                request.dateOfBirth(),
                request.address(),
                request.isActive()
        );
        return ResponseEntity.ok(traineeService.updateTraineeProfile(normalizedRequest));
    }

    @DeleteMapping("/{username}")
    @Operation(summary = "Delete trainee profile", description = "Hard deletes trainee profile and cascades deletion to associated trainings")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile deleted"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<Void> deleteTraineeProfile(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username) {

        log.info("DELETE /api/trainees/{} - Deleting trainee profile", username);
        traineeService.deleteTraineeProfile(username);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/unassigned-trainers")
    @Operation(
            summary = "Get unassigned active trainers",
            description = "Retrieves all active trainers who are not currently assigned to the specified trainee"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Unassigned active trainers retrieved"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<List<TrainerDto.Summary>> getUnassignedActiveTrainers(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username) {

        log.info("GET /api/trainees/{}/unassigned-trainers - Fetching unassigned active trainers", username);
        return ResponseEntity.ok(traineeService.getUnassignedTrainers(username));
    }

    @PutMapping("/{username}/trainers")
    @Operation(summary = "Update trainee's assigned trainers", description = "Replaces the list of trainers assigned to the trainee")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainers list updated"),
            @ApiResponse(responseCode = "400", description = "Validation error in trainers list"),
            @ApiResponse(responseCode = "404", description = "Trainee or one of the trainers not found")
    })
    public ResponseEntity<List<TrainerDto.Summary>> updateTrainersList(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,
            @Valid @RequestBody TraineeDto.UpdateTrainersListRequest request) {

        log.info("PUT /api/trainees/{}/trainers - Updating assigned trainers list", username);
        TraineeDto.UpdateTrainersListRequest normalizedRequest =
                new TraineeDto.UpdateTrainersListRequest(username, request.trainers());
        return ResponseEntity.ok(traineeService.updateTraineeTrainersList(normalizedRequest));
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get trainee trainings", description = "Retrieves trainee's trainings filtered by optional date range, trainer name, and training type")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings list retrieved"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<List<TrainingDto.TraineeTrainingResponse>> getTraineeTrainings(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,

            @Parameter(description = "Filter trainings starting from this date (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,

            @Parameter(description = "Filter trainings up to this date (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,

            @Parameter(description = "Filter by trainer's name")
            @RequestParam(required = false) String trainerName,

            @Parameter(description = "Filter by training type name")
            @RequestParam(required = false) String trainingType) {

        log.info("GET /api/trainees/{}/trainings - Fetching trainings with filters", username);
        return ResponseEntity.ok(
                traineeService.getTraineeTrainings(username, periodFrom, periodTo, trainerName, trainingType)
        );
    }

    @PatchMapping("/{username}")
    @Operation(summary = "Activate or deactivate trainee", description = "Changes trainee active status (non-idempotent state transition)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee activation status updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Trainee is already in the requested state"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<Void> updateTraineeStatus(
            @Parameter(description = "Trainee's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,
            @Valid @RequestBody AuthDto.ActivationRequest request) {

        log.info("PATCH /api/trainees/{} - Setting active status to {}", username, request.isActive());
        AuthDto.ActivationRequest normalizedRequest = new AuthDto.ActivationRequest(username, request.isActive());
        authService.setActivation(normalizedRequest);
        return ResponseEntity.ok().build();
    }
}
