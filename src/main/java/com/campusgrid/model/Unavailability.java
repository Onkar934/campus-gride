package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "faculty_unavailability", uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "day_no", "period_no"}))
public class Unavailability extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Faculty faculty;
    /** 0 = Monday */
    @Column(name = "day_no")
    private int day;
    @Column(name = "period_no")
    private int period;
}
