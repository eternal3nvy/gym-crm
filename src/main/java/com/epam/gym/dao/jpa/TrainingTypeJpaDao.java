package com.epam.gym.dao.jpa;

import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.model.TrainingType;
import jakarta.persistence.criteria.CriteriaQuery;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainingTypeJpaDao extends JpaDaoSupport implements TrainingTypeDao {
    @Override
    public List<TrainingType> findAll() {
        final var builder = entityManager.getCriteriaBuilder();
        final CriteriaQuery<TrainingType> query = builder.createQuery(TrainingType.class);
        final var type = query.from(TrainingType.class);
        return entityManager.createQuery(query.select(type)).getResultList();
    }

    @Override
    public Optional<TrainingType> findByName(final String name) {
        final var builder = entityManager.getCriteriaBuilder();
        final CriteriaQuery<TrainingType> query = builder.createQuery(TrainingType.class);
        final var type = query.from(TrainingType.class);
        query.select(type).where(builder.equal(type.get("name"), name));
        return entityManager.createQuery(query).getResultList().stream().findFirst();
    }
}
