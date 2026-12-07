package com.campusgrid.dao;

import com.campusgrid.model.Role;
import java.util.List;

public interface RoleDao {
    int count();

    List<Role> findAll();

    Role findById(long id);

    Role findByName(String name);

    long insert(Role role);

    void setPermissions(long roleId, List<String> permissions);
}
