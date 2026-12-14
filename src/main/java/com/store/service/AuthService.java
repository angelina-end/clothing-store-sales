package com.store.service;

import com.store.model.Role;
import com.store.model.User;

public interface AuthService {
    User login(String username, String password);

    void logout();

    User getCurrentUser();

    void requireRole(Role... roles);

    boolean hasRole(Role role);
}
