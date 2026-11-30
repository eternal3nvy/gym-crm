package com.epam.gym.dao;

import com.epam.gym.model.Training;

import java.time.LocalDate;
import java.util.List;

public interface TrainingDao extends Dao<Training> {
    List<Training> findTraineeTrainings(final String username, final LocalDate fromDate,
                                                final LocalDate toDate, final String trainerName,
                                                final String trainingType);

    List<Training> findTrainerTrainings(final String username, final LocalDate fromDate,
                                                final LocalDate toDate, final String traineeName);
}
