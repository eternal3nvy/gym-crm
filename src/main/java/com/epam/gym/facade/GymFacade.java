package com.epam.gym.facade;

import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Component
public class GymFacade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public GymFacade(final TraineeService traineeService,
                     final TrainerService trainerService,
                     final TrainingService trainingService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    public Trainee createTrainee(final Trainee trainee) {
        return traineeService.create(trainee);
    }

    public Trainer createTrainer(final Trainer trainer) {
        return trainerService.create(trainer);
    }

    public Trainee getTrainee(final String username, final String password) {
        return traineeService.getProfile(username, password);
    }

    public Trainer getTrainer(final String username, final String password) {
        return trainerService.getProfile(username, password);
    }

    public void changeTraineePassword(final String username, final String password,
                                      final String newPassword) {
        traineeService.changePassword(username, password, newPassword);
    }

    public void changeTrainerPassword(final String username, final String password,
                                     final String newPassword) {
        trainerService.changePassword(username, password, newPassword);
    }

    public Trainee updateTrainee(final String username, final String password,
                                 final Trainee changes) {
        return traineeService.updateProfile(username, password, changes);
    }

    public Trainer updateTrainer(final String username, final String password,
                                 final Trainer changes) {
        return trainerService.updateProfile(username, password, changes);
    }

    public boolean toggleTraineeActivation(final String username, final String password) {
        return traineeService.toggleActivation(username, password);
    }

    public boolean toggleTrainerActivation(final String username, final String password) {
        return trainerService.toggleActivation(username, password);
    }

    public boolean deleteTrainee(final String username, final String password) {
        return traineeService.deleteProfile(username, password);
    }

    public List<Training> getTraineeTrainings(final String username, final String password,
                                               final LocalDate fromDate, final LocalDate toDate,
                                               final String trainerName, final String trainingType) {
        return traineeService.getTrainings(username, password, fromDate, toDate, trainerName, trainingType);
    }

    public List<Training> getTrainerTrainings(final String username, final String password,
                                               final LocalDate fromDate, final LocalDate toDate,
                                               final String traineeName) {
        return trainerService.getTrainings(username, password, fromDate, toDate, traineeName);
    }

    public Training addTraining(final String username, final String password, final Training training) {
        return trainingService.addTraining(username, password, training);
    }

    public List<Trainer> getUnassignedTrainers(final String traineeUsername, final String password) {
        return traineeService.getUnassignedTrainers(traineeUsername, password);
    }

    public Trainee updateTraineeTrainers(final String username, final String password,
                                         final Set<String> trainerUsernames) {
        return traineeService.updateTrainers(username, password, trainerUsernames);
    }
}
