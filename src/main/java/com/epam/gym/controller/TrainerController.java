package com.epam.gym.controller;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TrainerService;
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
@RequestMapping("/api/trainers")
@RequiredArgsConstructor
@Tag(name = "Trainer Management", description = "Endpoints for trainer registration, profile management, and trainings")
public class TrainerController {

    private final TrainerService trainerService;
    private final AuthService authService;

    @PostMapping
    @Operation(summary = "Register a new trainer", description = "Creates a trainer profile and returns generated credentials")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer successfully registered"),
            @ApiResponse(responseCode = "400", description = "Invalid input data, unknown specialization, or user already exists as a trainee")
    })
    public ResponseEntity<AuthDto.RegistrationResponse> registerTrainer(
            @Valid @RequestBody TrainerDto.RegistrationRequest request) {

        log.info("POST /api/trainers - Registering trainer: {} {}", request.firstName(), request.lastName());
        AuthDto.RegistrationResponse response = trainerService.createTrainer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get trainer profile", description = "Retrieves trainer profile details and assigned trainees list")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer profile retrieved"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<TrainerDto.ProfileResponse> getTrainerProfile(
            @Parameter(description = "Trainer's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username) {

        log.info("GET /api/trainers/{} - Fetching trainer profile", username);
        return ResponseEntity.ok(trainerService.getTrainerProfile(username));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update trainer profile", description = "Updates trainer profile fields; username and specialization are read-only")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer profile updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<TrainerDto.UpdatedProfileResponse> updateTrainerProfile(
            @Parameter(description = "Trainer's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,
            @Valid @RequestBody TrainerDto.UpdateRequest request) {

        log.info("PUT /api/trainers/{} - Updating trainer profile", username);
        TrainerDto.UpdateRequest normalizedRequest = new TrainerDto.UpdateRequest(
                username,
                request.firstName(),
                request.lastName(),
                null,
                request.isActive()
        );
        return ResponseEntity.ok(trainerService.updateTrainerProfile(normalizedRequest));
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get trainer trainings", description = "Retrieves trainer's trainings filtered by optional date range and trainee name")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings list retrieved"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<List<TrainingDto.TrainerTrainingResponse>> getTrainerTrainings(
            @Parameter(description = "Trainer's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,

            @Parameter(description = "Filter trainings starting from this date (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,

            @Parameter(description = "Filter trainings up to this date (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,

            @Parameter(description = "Filter by trainee's name")
            @RequestParam(required = false) String traineeName) {

        log.info("GET /api/trainers/{}/trainings - Fetching trainings with filters", username);
        return ResponseEntity.ok(
                trainerService.getTrainerTrainings(username, periodFrom, periodTo, traineeName)
        );
    }

    @PatchMapping("/{username}")
    @Operation(summary = "Activate or deactivate trainer", description = "Changes trainer active status (non-idempotent state transition)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer activation status updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Trainer is already in the requested state"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<Void> updateTrainerStatus(
            @Parameter(description = "Trainer's unique username", required = true)
            @PathVariable @NotBlank(message = "{validation.user.username.required}") String username,
            @Valid @RequestBody AuthDto.ActivationRequest request) {

        log.info("PATCH /api/trainers/{} - Setting active status to {}", username, request.isActive());
        AuthDto.ActivationRequest normalizedRequest = new AuthDto.ActivationRequest(username, request.isActive());
        authService.setActivation(normalizedRequest);
        return ResponseEntity.ok().build();
    }
}
