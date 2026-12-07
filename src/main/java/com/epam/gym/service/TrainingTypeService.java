package com.epam.gym.service;

import com.epam.gym.dto.TrainingDto;

import java.util.List;

public interface TrainingTypeService {
    List<TrainingDto.TrainingTypeResponse> getAll();
}
