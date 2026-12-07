package com.campusgrid.model;

import com.campusgrid.util.Json;
import java.util.Map;

public class User implements Json.JsonSource {
    private long id;
    private String username;
    private String passwordHash;
    private String fullName;
    private boolean enabled = true;
    private long roleId;
    private Long departmentId;
    private Long facultyId;
    private Long sectionId;

    public Map<String, Object> toJson() {
        return Json.map("id", id, "username", username, "fullName", fullName, "enabled", enabled, "role", roleId,
                "department", departmentId, "faculty", facultyId, "section", sectionId);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public long getRoleId() { return roleId; }
    public void setRoleId(long roleId) { this.roleId = roleId; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Long getFacultyId() { return facultyId; }
    public void setFacultyId(Long facultyId) { this.facultyId = facultyId; }
    public Long getSectionId() { return sectionId; }
    public void setSectionId(Long sectionId) { this.sectionId = sectionId; }
}
