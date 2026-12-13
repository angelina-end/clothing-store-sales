package com.store.dao;

import com.store.model.User;

import java.util.Optional;

public interface UserDao {
    Optional<User> findByUsername(String username);
}
