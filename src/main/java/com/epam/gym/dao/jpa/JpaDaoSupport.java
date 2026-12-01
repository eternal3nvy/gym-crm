package com.epam.gym.dao.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

abstract class JpaDaoSupport {
    @PersistenceContext
    protected EntityManager entityManager;
}
