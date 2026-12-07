package com.epam.gym.service;

import com.epam.gym.dto.AuthDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.dto.TrainingDto;

import java.time.LocalDate;
import java.util.List;

public interface TrainerService {
    AuthDto.RegistrationResponse createTrainer(TrainerDto.RegistrationRequest request);
    TrainerDto.ProfileResponse getTrainerProfile(String username);
    TrainerDto.UpdatedProfileResponse updateTrainerProfile(TrainerDto.UpdateRequest request);
    List<TrainingDto.TrainerTrainingResponse> getTrainerTrainings(
            String username, LocalDate fromDate, LocalDate toDate, String traineeName);
}
