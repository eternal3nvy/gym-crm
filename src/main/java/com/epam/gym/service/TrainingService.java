package com.epam.gym.service;

import com.epam.gym.dto.TrainingDto;

public interface TrainingService {
    void addTraining(TrainingDto.AddRequest request);
}
