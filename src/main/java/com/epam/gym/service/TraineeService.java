package com.epam.gym.service;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;

import java.time.LocalDate;
import java.util.List;

public interface TraineeService {
    AuthDto.RegistrationResponse createTrainee(TraineeDto.RegistrationRequest request);
    TraineeDto.ProfileResponse getTraineeProfile(String username);
    TraineeDto.UpdatedProfileResponse updateTraineeProfile(TraineeDto.UpdateRequest request);
    void deleteTraineeProfile(String username);
    List<TrainingDto.TraineeTrainingResponse> getTraineeTrainings(
            String username, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingType);
    List<TrainerDto.Summary> getUnassignedTrainers(String traineeUsername);
    List<TrainerDto.Summary> updateTraineeTrainersList(TraineeDto.UpdateTrainersListRequest request);
}
