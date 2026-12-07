package com.epam.gym.controller;

import com.epam.gym.dto.TrainingDto;
import com.epam.gym.service.TrainingService;
import com.epam.gym.service.TrainingTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Training Management", description = "Endpoints for creating trainings and retrieving training types")
public class TrainingController {

    private final TrainingService trainingService;
    private final TrainingTypeService trainingTypeService;

    @PostMapping("/trainings")
    @Operation(summary = "Add a new training", description = "Creates a new training session between a trainee and a trainer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training successfully created"),
            @ApiResponse(responseCode = "400", description = "Validation failed in request body"),
            @ApiResponse(responseCode = "404", description = "Trainee or trainer not found")
    })
    public ResponseEntity<Void> addTraining(
            @Valid @RequestBody TrainingDto.AddRequest request) {

        log.info("POST /api/trainings - Adding training '{}' for trainee '{}' with trainer '{}'",
                request.trainingName(), request.traineeUsername(), request.trainerUsername());
        trainingService.addTraining(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/training-types")
    @Operation(summary = "Get all training types", description = "Retrieves the constant list of available training types")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types retrieved")
    })
    public ResponseEntity<List<TrainingDto.TrainingTypeResponse>> getTrainingTypes() {
        log.info("GET /api/training-types - Fetching all training types");
        return ResponseEntity.ok(trainingTypeService.getAll());
    }
}
