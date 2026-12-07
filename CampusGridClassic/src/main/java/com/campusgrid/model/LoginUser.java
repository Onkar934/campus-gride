package com.campusgrid.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The signed-in person kept in the HttpSession: who they are, their role and what that role may do. */
public class LoginUser {
    private final long userId;
    private final String username;
    private final String fullName;
    private final boolean enabled;
    private final String roleName;
    private final String roleLabel;
    private final String roleColor;
    private final Long departmentId;
    private final Long facultyId;
    private final Long sectionId;
    /** permission name -> true, so a JSP can write ${perm.FLOORPLAN_VIEW}. */
    private final Map<String, Boolean> perm = new HashMap<String, Boolean>();

    public LoginUser(User u, Role r) {
        this.userId = u.getId();
        this.username = u.getUsername();
        this.fullName = u.getFullName();
        this.enabled = u.isEnabled();
        this.roleName = r.getName();
        this.roleLabel = r.getLabel();
        this.roleColor = r.getColor();
        this.departmentId = u.getDepartmentId();
        this.facultyId = u.getFacultyId();
        this.sectionId = u.getSectionId();
        List<String> list = r.getPermissions();
        for (String p : list) perm.put(p, Boolean.TRUE);
    }

    public boolean has(String permission) {
        return perm.containsKey(permission);
    }

    public long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public boolean isEnabled() { return enabled; }
    public String getRoleName() { return roleName; }
    public String getRoleLabel() { return roleLabel; }
    public String getRoleColor() { return roleColor; }
    public Long getDepartmentId() { return departmentId; }
    public Long getFacultyId() { return facultyId; }
    public Long getSectionId() { return sectionId; }
    public Map<String, Boolean> getPerm() { return perm; }
}
