package com.epam.gym.service;

import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface TraineeService {
    Trainee create(Trainee trainee);
    Trainee getProfile(String username, String password);
    void changePassword(String username, String password, String newPassword);
    Trainee updateProfile(String username, String password, Trainee changes);
    boolean toggleActivation(String username, String password);
    boolean deleteProfile(String username, String password);
    List<Training> getTrainings(String username, String password, LocalDate fromDate,
                                LocalDate toDate, String trainerName, String trainingType);
    List<Trainer> getUnassignedTrainers(String username, String password);
    Trainee updateTrainers(String username, String password, Set<String> trainerUsernames);
}
