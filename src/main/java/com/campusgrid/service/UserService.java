package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.AccessService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private static final String ADMIN = "ADMIN";

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final FacultyRepository faculty;
    private final SectionRepository sections;
    private final PasswordEncoder encoder;
    private final AccessService access;
    private final AuditService audit;

    public record UserView(Long id, String username, String fullName, boolean enabled, Long role, Long department, Long faculty, Long section) {}
    /** password is optional on update and required on create. */
    public record UserForm(String username, String fullName, String password, boolean enabled, Long role, Long department, Long faculty, Long section) {}

    @Transactional(readOnly = true)
    public List<UserView> list() {
        return users.findAll().stream().map(u -> new UserView(u.getId(), u.getUsername(), u.getFullName(), u.isEnabled(), u.getRole().getId(),
                u.getDepartment() == null ? null : u.getDepartment().getId(), u.getFaculty() == null ? null : u.getFaculty().getId(),
                u.getSection() == null ? null : u.getSection().getId())).toList();
    }

    public void save(Long id, UserForm f) {
        AppUser u = id == null ? new AppUser() : users.findById(id).orElseThrow(() -> new NotFoundException("User"));
        if (f.role() == null) throw new IllegalArgumentException("Choose a role");
        Role role = roles.findById(f.role()).orElseThrow(() -> new IllegalArgumentException("Unknown role"));
        // Stops someone who may only manage users from handing out, or taking over, a more powerful account.
        requireNotAbove(role);
        if (id != null) requireNotAbove(u.getRole());

        if (f.username() == null || !f.username().matches("[A-Za-z0-9._-]{3,40}")) {
            throw new IllegalArgumentException("Username needs 3-40 letters, digits, dots, dashes or underscores");
        }
        if (f.fullName() == null || f.fullName().isBlank() || f.fullName().length() > 80) throw new IllegalArgumentException("Full name is required (80 characters at most)");
        boolean hasPassword = f.password() != null && !f.password().isEmpty();
        if (id == null && !hasPassword) throw new IllegalArgumentException("Password is required");

        boolean losesAdmin = id != null && u.getRole().getName().equals(ADMIN) && u.isEnabled() && (!f.enabled() || !role.getName().equals(ADMIN));
        if (losesAdmin && users.countByRole_NameAndEnabledTrue(ADMIN) <= 1) throw new IllegalArgumentException("At least one active administrator is needed");

        u.setUsername(f.username());
        u.setFullName(f.fullName().trim());
        u.setEnabled(f.enabled());
        u.setRole(role);
        u.setDepartment(f.department() == null ? null : departments.findById(f.department()).orElseThrow());
        u.setFaculty(f.faculty() == null ? null : faculty.findById(f.faculty()).orElseThrow());
        u.setSection(f.section() == null ? null : sections.findById(f.section()).orElseThrow());
        if (hasPassword) u.setPasswordHash(hash(f.password()));
        users.saveAndFlush(u);
        audit.log(id == null ? "CREATE_USER" : "UPDATE_USER", u.getUsername() + " as " + role.getName() + (u.isEnabled() ? "" : " (disabled)"));
    }

    public void changeOwnPassword(String current, String next) {
        AppUser u = users.findById(access.user().getUserId()).orElseThrow();
        if (!encoder.matches(current, u.getPasswordHash())) throw new IllegalArgumentException("Current password is wrong");
        u.setPasswordHash(hash(next));
        audit.log("CHANGE_PASSWORD", u.getUsername());
    }

    public void setPermissions(Long roleId, Set<Permission> permissions) {
        Role r = roles.findById(roleId).orElseThrow(() -> new NotFoundException("Role"));
        if (r.getName().equals(ADMIN) && !permissions.containsAll(Set.of(Permission.ROLE_MANAGE, Permission.USER_MANAGE))) {
            throw new IllegalArgumentException("Administrators must keep user and role management");
        }
        r.getPermissions().clear();
        r.getPermissions().addAll(permissions);
        audit.log("ROLE_PERMISSIONS", r.getName() + " = " + new TreeSet<>(permissions));
    }

    private void requireNotAbove(Role role) {
        for (Permission p : role.getPermissions()) {
            if (EnumSet.of(Permission.ROLE_MANAGE, Permission.USER_MANAGE).contains(p) && !access.has(p)) {
                throw new AccessDeniedException("You cannot manage accounts with more power than yours");
            }
        }
    }

    private String hash(String raw) {
        if (raw == null || raw.length() < 8 || raw.length() > 64) throw new IllegalArgumentException("Password needs 8 to 64 characters");
        return encoder.encode(raw);
    }
}
