package com.epam.gym.service;

import com.epam.gym.model.Training;

import java.util.List;

public interface TrainingService {
    Training addTraining(String username, String password, Training training);
}
