package com.epam.gym.dao;

import java.util.Set;

public interface UserDao<T> extends Dao<T> {

    Set<String> findUsernamesStartingWith(String prefix);
}
