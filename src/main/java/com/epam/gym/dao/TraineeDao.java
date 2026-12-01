package com.epam.gym.dao;

import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TraineeDao extends UserDao<Trainee> {
    boolean deleteById(Long id);
    boolean deleteByUsername(String username);
    Optional<Trainee> findByUsername(String username);
    List<Training> findTrainingsByUsername(String username, LocalDate fromDate, LocalDate toDate,
                                           String trainerName, String trainingType);
    List<Trainer> findUnassignedTrainers(String traineeUsername);
}
