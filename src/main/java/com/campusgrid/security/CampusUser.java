package com.campusgrid.security;

import com.campusgrid.model.AppUser;
import com.campusgrid.model.Permission;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** The logged-in principal: authorities (role + permissions) plus the ids that limit its data scope. */
@Getter
public class CampusUser extends User {
    private final Long userId;
    private final String fullName;
    private final String roleName;
    private final String roleLabel;
    private final String roleColor;
    private final Long departmentId;
    private final Long facultyId;
    private final Long sectionId;

    public CampusUser(AppUser u, boolean notLocked) {
        super(u.getUsername(), u.getPasswordHash(), u.isEnabled(), true, true, notLocked, authorities(u));
        userId = u.getId();
        fullName = u.getFullName();
        roleName = u.getRole().getName();
        roleLabel = u.getRole().getLabel();
        roleColor = u.getRole().getColor();
        departmentId = u.getDepartment() == null ? null : u.getDepartment().getId();
        facultyId = u.getFaculty() == null ? null : u.getFaculty().getId();
        sectionId = u.getSection() == null ? null : u.getSection().getId();
    }

    private static List<GrantedAuthority> authorities(AppUser u) {
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_" + u.getRole().getName()));
        u.getRole().getPermissions().forEach(p -> list.add(new SimpleGrantedAuthority(p.name())));
        return list;
    }

    public boolean has(Permission p) {
        return getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(p.name()));
    }
}
