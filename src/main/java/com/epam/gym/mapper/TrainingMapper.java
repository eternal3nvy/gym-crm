package com.epam.gym.mapper;

import com.epam.gym.dto.TrainingDto;
import com.epam.gym.model.Training;
import com.epam.gym.model.TrainingType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;

@Mapper(componentModel = "spring")
public interface TrainingMapper {

    @Mapping(source = "trainingType.name", target = "trainingType")
    @Mapping(
            target = "trainerName",
            expression = "java(training.getTrainer().getUser().getFirstName() + \" \" + training.getTrainer().getUser().getLastName())"
    )
    TrainingDto.TraineeTrainingResponse toTraineeTrainingResponse(Training training);

    List<TrainingDto.TraineeTrainingResponse> toTraineeTrainingResponseList(List<Training> trainings);

    @Mapping(source = "trainingType.name", target = "trainingType")
    @Mapping(
            target = "traineeName",
            expression = "java(training.getTrainee().getUser().getFirstName() + \" \" + training.getTrainee().getUser().getLastName())"
    )
    TrainingDto.TrainerTrainingResponse toTrainerTrainingResponse(Training training);

    List<TrainingDto.TrainerTrainingResponse> toTrainerTrainingResponseList(List<Training> trainings);

    @Mapping(source = "name", target = "trainingType")
    TrainingDto.TrainingTypeResponse toTrainingTypeResponse(TrainingType trainingType);

    List<TrainingDto.TrainingTypeResponse> toTrainingTypeResponseList(List<TrainingType> trainingTypes);

    default Date map(final LocalDate date) {
        return date == null ? null : Date.from(date.atStartOfDay(ZoneOffset.UTC).toInstant());
    }
}
