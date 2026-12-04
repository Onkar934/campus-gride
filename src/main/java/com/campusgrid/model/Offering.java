package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "offerings", uniqueConstraints = @UniqueConstraint(columnNames = {"section_id", "course_id", "batch"}))
public class Offering extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Section section;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Course course;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Faculty faculty;
    /** Part of the section that attends, e.g. B1; null means everyone. */
    @Column(length = 10)
    private String batch;
    /** Offerings of one section with the same value are always held at the same time (batches, electives). */
    @Column(length = 30)
    private String parallelGroup;
    /** Students attending; null means the whole section. */
    private Integer groupSize;

    public int size() {
        return groupSize == null ? section.getStrength() : groupSize;
    }
}
