package com.campusgrid.dao;

import com.campusgrid.model.User;
import java.util.List;

public interface UserDao {
    User findByUsername(String username);

    User findById(long id);

    List<User> findAll();

    long insert(User user);

    void update(User user);

    void updatePassword(long id, String passwordHash);

    int countEnabledWithRole(String roleName);
}
