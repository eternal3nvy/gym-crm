package com.epam.gym.dao.jpa;

import com.epam.gym.dao.Dao;
import jakarta.persistence.criteria.CriteriaQuery;

import java.util.List;
import java.util.Optional;

public abstract class AbstractJpaDao<T> extends JpaDaoSupport implements Dao<T> {
    private final Class<T> entityClass;

    protected AbstractJpaDao(final Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public T save(final T entity) {
        if (entity == null) {
            throw new IllegalArgumentException(entityClass.getSimpleName() + " must not be null");
        }
        return entityManager.merge(entity);
    }

    @Override
    public Optional<T> findById(final Long id) {
        return Optional.ofNullable(entityManager.find(entityClass, id));
    }

    @Override
    public List<T> findAll() {
        final var builder = entityManager.getCriteriaBuilder();
        final CriteriaQuery<T> query = builder.createQuery(entityClass);
        final var entity = query.from(entityClass);
        return entityManager.createQuery(query.select(entity)).getResultList();
    }
}
