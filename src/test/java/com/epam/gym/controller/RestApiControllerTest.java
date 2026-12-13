package com.epam.gym.controller;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.GlobalExceptionHandler;
import com.epam.gym.exception.InvalidCredentialsException;
import com.epam.gym.filter.RestLoggingFilter;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import com.epam.gym.service.TrainingTypeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RestApiControllerTest {

    private AuthService authService;
    private TraineeService traineeService;
    private TrainerService trainerService;
    private TrainingService trainingService;
    private TrainingTypeService trainingTypeService;
    private LocalValidatorFactoryBean validator;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        traineeService = mock(TraineeService.class);
        trainerService = mock(TrainerService.class);
        trainingService = mock(TrainingService.class);
        trainingTypeService = mock(TrainingTypeService.class);
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        MethodValidationPostProcessor methodValidation = new MethodValidationPostProcessor();
        methodValidation.setValidator(validator);
        methodValidation.afterPropertiesSet();

        AuthController authController = (AuthController) methodValidation.postProcessAfterInitialization(
                new AuthController(authService), "authController");
        TraineeController traineeController = (TraineeController) methodValidation.postProcessAfterInitialization(
                new TraineeController(traineeService, authService), "traineeController");
        TrainerController trainerController = (TrainerController) methodValidation.postProcessAfterInitialization(
                new TrainerController(trainerService, authService), "trainerController");

        mockMvc = MockMvcBuilders.standaloneSetup(
                        authController,
                        traineeController,
                        trainerController,
                        new TrainingController(trainingService, trainingTypeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .addFilters(new RestLoggingFilter())
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    @Test
    void registersTraineeAndReturnsCredentials() throws Exception {
        when(traineeService.createTrainee(any())).thenReturn(
                new AuthDto.RegistrationResponse("Jane.Doe", "secret"));

        mockMvc.perform(post("/api/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Jane","lastName":"Doe","dateOfBirth":"1990-01-02","address":"Street"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("Jane.Doe"))
                .andExpect(jsonPath("$.password").value("secret"))
                .andExpect(header().exists(RestLoggingFilter.TRANSACTION_ID_HEADER));
    }

    @Test
    void registersTrainer() throws Exception {
        when(trainerService.createTrainer(any())).thenReturn(
                new AuthDto.RegistrationResponse("Alex.Coach", "secret"));

        mockMvc.perform(post("/api/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alex","lastName":"Coach","specialization":"Strength"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("Alex.Coach"));
    }

    @Test
    void loginAuthenticatesAndRejectsBlankParameters() throws Exception {
        mockMvc.perform(get("/api/auth/login")
                        .param("username", "Jane.Doe")
                        .param("password", "secret")
                        .header(RestLoggingFilter.TRANSACTION_ID_HEADER, "request-123"))
                .andExpect(status().isOk())
                .andExpect(header().string(RestLoggingFilter.TRANSACTION_ID_HEADER, "request-123"));
        verify(authService).login("Jane.Doe", "secret");

        mockMvc.perform(get("/api/auth/login").param("username", "").param("password", "secret"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.transactionId").exists());
    }

    @Test
    void changesPassword() throws Exception {
        mockMvc.perform(put("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"Jane.Doe","oldPassword":"old","newPassword":"new"}
                                """))
                .andExpect(status().isOk());
        verify(authService).changePassword(new AuthDto.ChangeLoginRequest("Jane.Doe", "old", "new"));
    }

    @Test
    void retrievesTraineeProfile() throws Exception {
        when(traineeService.getTraineeProfile("Jane.Doe")).thenReturn(
                new TraineeDto.ProfileResponse("Jane", "Doe", null, "Street", true, List.of()));

        mockMvc.perform(get("/api/trainees/Jane.Doe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"));
    }

    @Test
    void updatesTraineeWithPathUsernameAndRejectsPastDateViolation() throws Exception {
        when(traineeService.updateTraineeProfile(any())).thenReturn(
                new TraineeDto.UpdatedProfileResponse("Jane.Doe", "Jane", "Smith", null, null, true, List.of()));

        mockMvc.perform(put("/api/trainees/Jane.Doe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"other","firstName":"Jane","lastName":"Smith","isActive":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Jane.Doe"));

        mockMvc.perform(put("/api/trainees/Jane.Doe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Jane","lastName":"Smith","dateOfBirth":"2999-01-01","isActive":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists());
    }

    @Test
    void deletesTrainee() throws Exception {
        mockMvc.perform(delete("/api/trainees/Jane.Doe")).andExpect(status().isOk());
        verify(traineeService).deleteTraineeProfile("Jane.Doe");
    }

    @Test
    void retrievesTrainerProfile() throws Exception {
        when(trainerService.getTrainerProfile("Alex.Coach")).thenReturn(
                new TrainerDto.ProfileResponse("Alex", "Coach", "Strength", true, List.of()));

        mockMvc.perform(get("/api/trainers/Alex.Coach"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("Strength"));
    }

    @Test
    void updatesTrainerUsingPathUsernameAndReadOnlySpecialization() throws Exception {
        when(trainerService.updateTrainerProfile(any())).thenReturn(
                new TrainerDto.UpdatedProfileResponse("Alex.Coach", "Alex", "Coach", "Strength", true, List.of()));

        mockMvc.perform(put("/api/trainers/Alex.Coach")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"other","firstName":"Alex","lastName":"Coach","specialization":"Changed","isActive":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("Strength"));

        verify(trainerService).updateTrainerProfile(argThat(request ->
                request.username().equals("Alex.Coach") && request.specialization() == null));
    }

    @Test
    void retrievesUnassignedTrainers() throws Exception {
        when(traineeService.getUnassignedTrainers("Jane.Doe")).thenReturn(List.of());
        mockMvc.perform(get("/api/trainees/Jane.Doe/unassigned-trainers"))
                .andExpect(status().isOk())
                .andExpect(content().string("[]"));
    }

    @Test
    void updatesTraineeTrainerAssignmentsAndRejectsEmptyList() throws Exception {
        when(traineeService.updateTraineeTrainersList(any())).thenReturn(List.of());

        mockMvc.perform(put("/api/trainees/Jane.Doe/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"traineeUsername":"other","trainers":[{"trainerUsername":"Alex.Coach"}]}
                                """))
                .andExpect(status().isOk());
        verify(traineeService).updateTraineeTrainersList(argThat(request ->
                request.traineeUsername().equals("Jane.Doe") && request.trainers().size() == 1));

        mockMvc.perform(put("/api/trainees/Jane.Doe/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trainers":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.trainers").exists());
    }

    @Test
    void retrievesTraineeTrainingsAndBindsDateFilters() throws Exception {
        when(traineeService.getTraineeTrainings(anyString(), any(), any(), any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/trainees/Jane.Doe/trainings")
                        .param("periodFrom", "2025-01-02")
                        .param("periodTo", "2025-02-03")
                        .param("trainerName", "Alex")
                        .param("trainingType", "Strength"))
                .andExpect(status().isOk())
                .andExpect(content().string("[]"));

        verify(traineeService).getTraineeTrainings(
                "Jane.Doe", LocalDate.of(2025, 1, 2), LocalDate.of(2025, 2, 3), "Alex", "Strength");
        mockMvc.perform(get("/api/trainees/Jane.Doe/trainings").param("periodFrom", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void retrievesTrainerTrainingsAndBindsDateFilters() throws Exception {
        when(trainerService.getTrainerTrainings(anyString(), any(), any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/trainers/Alex.Coach/trainings")
                        .param("periodFrom", "2025-01-02")
                        .param("periodTo", "2025-02-03")
                        .param("traineeName", "Jane"))
                .andExpect(status().isOk())
                        .andExpect(content().string("[]"));

        verify(trainerService).getTrainerTrainings(
                "Alex.Coach", LocalDate.of(2025, 1, 2), LocalDate.of(2025, 2, 3), "Jane");
    }

    @Test
    void addsTraining() throws Exception {
        mockMvc.perform(post("/api/trainings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"traineeUsername":"Jane.Doe","trainerUsername":"Alex.Coach","trainingName":"Workout","trainingDate":"2025-01-02","trainingDuration":60}
                                """))
                .andExpect(status().isOk());
        verify(trainingService).addTraining(any(TrainingDto.AddRequest.class));
    }

    @Test
    void changesTraineeActivationAndMapsConflicts() throws Exception {
        mockMvc.perform(patch("/api/trainees/Jane.Doe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());
        verify(authService).setActivation(new AuthDto.ActivationRequest("Jane.Doe", false));

        doThrow(new IllegalStateException("Already active"))
                .when(authService).setActivation(new AuthDto.ActivationRequest("Jane.Doe", true));
        mockMvc.perform(patch("/api/trainees/Jane.Doe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.transactionId").exists());
    }

    @Test
    void changesTrainerActivation() throws Exception {
        mockMvc.perform(patch("/api/trainers/Alex.Coach")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());
        verify(authService).setActivation(new AuthDto.ActivationRequest("Alex.Coach", false));
    }

    @Test
    void retrievesTrainingTypesAndMapsNotFound() throws Exception {
        when(trainingTypeService.getAll()).thenReturn(List.of(new TrainingDto.TrainingTypeResponse(1L, "Strength")));

        mockMvc.perform(get("/api/training-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingType").value("Strength"));

        when(traineeService.getTraineeProfile("missing")).thenThrow(new EntityNotFoundException("not found"));
        mockMvc.perform(get("/api/trainees/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.transactionId").exists());
    }

    @Test
    void mapsMalformedRequestsInvalidArgumentsAndUnexpectedErrors() throws Exception {
        mockMvc.perform(post("/api/trainings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.transactionId").exists());

        mockMvc.perform(get("/api/auth/login").param("password", "secret"))
                .andExpect(status().isBadRequest());

        doThrow(new InvalidCredentialsException()).when(authService).login("Jane.Doe", "wrong");
        mockMvc.perform(get("/api/auth/login").param("username", "Jane.Doe").param("password", "wrong"))
                .andExpect(status().isUnauthorized());

        when(traineeService.getTraineeProfile("invalid"))
                .thenThrow(new IllegalArgumentException("Invalid username"));
        mockMvc.perform(get("/api/trainees/invalid")).andExpect(status().isBadRequest());

        when(traineeService.getTraineeProfile("unexpected")).thenThrow(new RuntimeException("internal"));
        mockMvc.perform(get("/api/trainees/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
