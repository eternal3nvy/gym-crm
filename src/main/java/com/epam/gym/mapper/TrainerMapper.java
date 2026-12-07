package com.epam.gym.mapper;

import com.epam.gym.dto.TraineeDto;
import com.epam.gym.dto.TrainerDto;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TrainerMapper {

    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "user.firstName", target = "firstName")
    @Mapping(source = "user.lastName", target = "lastName")
    @Mapping(source = "specialization.name", target = "specialization")
    TrainerDto.Summary toSummary(Trainer trainer);

    List<TrainerDto.Summary> toSummaryList(List<Trainer> trainers);

    @Mapping(source = "user.firstName", target = "firstName")
    @Mapping(source = "user.lastName", target = "lastName")
    @Mapping(source = "specialization.name", target = "specialization")
    @Mapping(source = "user.active", target = "isActive")
    TrainerDto.ProfileResponse toProfileResponse(Trainer trainer);

    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "user.firstName", target = "firstName")
    @Mapping(source = "user.lastName", target = "lastName")
    @Mapping(source = "specialization.name", target = "specialization")
    @Mapping(source = "user.active", target = "isActive")
    TrainerDto.UpdatedProfileResponse toUpdatedProfileResponse(Trainer trainer);

    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "user.firstName", target = "firstName")
    @Mapping(source = "user.lastName", target = "lastName")
    TraineeDto.Summary toTraineeSummary(Trainee trainee);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "specialization", ignore = true)
    @Mapping(target = "trainees", ignore = true)
    @Mapping(target = "username", ignore = true)
    @Mapping(target = "user.username", ignore = true)
    @Mapping(source = "firstName", target = "user.firstName")
    @Mapping(source = "lastName", target = "user.lastName")
    @Mapping(source = "isActive", target = "user.active")
    void updateEntityFromDto(TrainerDto.UpdateRequest dto, @MappingTarget Trainer trainer);
}
