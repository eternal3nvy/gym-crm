package com.epam.gym.dao.jpa;

import com.epam.gym.dao.TrainerDao;
import com.epam.gym.model.Trainer;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class TrainerJpaDao extends AbstractJpaDao<Trainer> implements TrainerDao {
    public TrainerJpaDao() {
        super(Trainer.class);
    }

    @Override
    public Optional<Trainer> findByUsername(final String username) {
        return entityManager.createQuery("""
                        select trainer from Trainer trainer
                        join fetch trainer.user
                        join fetch trainer.specialization
                        where trainer.user.username = :username
                        """, Trainer.class)
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<Trainer> findByUsernames(final Set<String> usernames) {
        if (usernames == null || usernames.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery("""
                        select trainer from Trainer trainer
                        join fetch trainer.user
                        join fetch trainer.specialization
                        where trainer.user.username in :usernames
                        """, Trainer.class)
                .setParameter("usernames", usernames)
                .getResultList();
    }

    @Override
    public java.util.List<Trainer> findAll() {
        return entityManager.createQuery("""
                        select trainer from Trainer trainer
                        join fetch trainer.user
                        join fetch trainer.specialization
                        """, Trainer.class)
                .getResultList();
    }

    @Override
    public Set<String> findUsernamesStartingWith(final String prefix) {
        return entityManager.createQuery("""
                        select trainer.user.username from Trainer trainer
                        where trainer.user.username like :prefix
                        """, String.class)
                .setParameter("prefix", prefix + "%")
                .getResultStream()
                .collect(Collectors.toSet());
    }
}
