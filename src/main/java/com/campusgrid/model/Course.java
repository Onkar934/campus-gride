package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "courses")
public class Course extends BaseEntity {
    @Column(nullable = false, unique = true, length = 15)
    private String code;
    @Column(nullable = false, length = 80)
    private String name;
    /** What the timetable cell shows, e.g. DL Lab. */
    @Column(nullable = false, length = 30)
    private String shortName;
    @Column(length = 9)
    private String color;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Department department;
    private int sessionsPerWeek;
    /** Consecutive periods per session: 1 for theory, 2 for labs. */
    private int blockLength = 1;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private RoomType roomType;
}
