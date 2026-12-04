package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "sections")
public class Section extends BaseEntity {
    @Column(nullable = false, unique = true, length = 20)
    private String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Department department;
    private int semester;
    private int strength;
    /** Division letter printed on the timetable, e.g. A. */
    @Column(length = 10)
    private String division;
}
