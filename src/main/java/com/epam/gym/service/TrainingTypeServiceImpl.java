package com.epam.gym.service;

import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.TrainingDto;
import com.epam.gym.mapper.TrainingMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrainingTypeServiceImpl implements TrainingTypeService {
    private final TrainingTypeDao trainingTypeDao;
    private final TrainingMapper trainingMapper;

    public TrainingTypeServiceImpl(final TrainingTypeDao trainingTypeDao, final TrainingMapper trainingMapper) {
        this.trainingTypeDao = trainingTypeDao;
        this.trainingMapper = trainingMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingDto.TrainingTypeResponse> getAll() {
        return trainingMapper.toTrainingTypeResponseList(trainingTypeDao.findAll());
    }
}
