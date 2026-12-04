package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "users")
public class AppUser extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String username;
    /** BCrypt hash, never the raw password. */
    @Column(nullable = false, length = 100)
    private String passwordHash;
    @Column(nullable = false, length = 80)
    private String fullName;
    private boolean enabled = true;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    private Role role;
    /** Data scope: which department a HOD may edit. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Department department;
    /** Data scope: whose timetable a FACULTY user owns. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Faculty faculty;
    /** Data scope: whose timetable a STUDENT user owns. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Section section;
}
