package com.epam.gym.dao;

import com.epam.gym.model.Trainer;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TrainerDao extends UserDao<Trainer>{
    Optional<Trainer> findByUsername(String username);
    List<Trainer> findByUsernames(Set<String> usernames);
}
