package com.epam.gym.service;

import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;

import java.time.LocalDate;
import java.util.List;

public interface TrainerService {
    Trainer create(Trainer trainer);
    Trainer getProfile(String username, String password);
    void changePassword(String username, String password, String newPassword);
    Trainer updateProfile(String username, String password, Trainer changes);
    boolean toggleActivation(String username, String password);
    List<Training> getTrainings(String username, String password, LocalDate fromDate,
                                LocalDate toDate, String traineeName);
}
