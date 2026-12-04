package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "periods")
public class Period extends BaseEntity {
    /** 0-based teaching order within the day. */
    @Column(unique = true)
    private int ordinalNo;
    @Column(nullable = false, length = 10)
    private String label;
    @Column(nullable = false, length = 5)
    private String startTime;
    @Column(nullable = false, length = 5)
    private String endTime;
    /** Name of the break following this period (e.g. Lunch), or null. Blocks never span a break. */
    @Column(length = 30)
    private String breakAfter;
}
