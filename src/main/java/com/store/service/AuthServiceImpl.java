package com.store.service;

import com.store.dao.UserDao;
import com.store.exception.BusinessException;
import com.store.exception.ValidationException;
import com.store.model.Role;
import com.store.model.User;
import com.store.util.PasswordUtil;

import java.util.Optional;

public class AuthServiceImpl implements AuthService {

    private final UserDao userDao;
    private User currentUser;

    public AuthServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Логин не может быть пустым");
        }
        if (password == null || password.isBlank()) {
            throw new ValidationException("Пароль не может быть пустым");
        }
        if (!username.trim().matches("[A-Za-z0-9_.-]{3,50}")) {
            throw new ValidationException("Логин: 3–50 латинских букв, цифр или знаков _ . -");
        }
        Optional<User> opt = userDao.findByUsername(username.trim());
        if (opt.isEmpty()) {
            throw new BusinessException("Неверный логин или пароль");
        }
        User user = opt.get();
        if (!user.isActive()) {
            throw new BusinessException("Учётная запись отключена");
        }
        if (!PasswordUtil.verifyPassword(password, user.getSalt(), user.getPasswordHash())) {
            throw new BusinessException("Неверный логин или пароль");
        }
        this.currentUser = user;//вход
        return user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void requireRole(Role... roles) {
        if (currentUser == null) {
            throw new BusinessException("Требуется авторизация");
        }
        for (Role r : roles) {
            if (currentUser.getRole() == r) {
                return;
            }
        }
        throw new BusinessException("Недостаточно прав для выполнения операции");
    }

    public boolean hasRole(Role role) {
        return currentUser != null && currentUser.getRole() == role;
    }
}
