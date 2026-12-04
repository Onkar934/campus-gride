package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "schedule_entries", indexes = @Index(columnList = "timetable_id, day_no, start_period"))
public class ScheduleEntry extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Timetable timetable;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Offering offering;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Room room;
    @Column(name = "day_no")
    private int day;
    @Column(name = "start_period")
    private int startPeriod;
    @Column(name = "block_length")
    private int length;

    public boolean overlaps(int d, int start, int len) {
        return day == d && start < startPeriod + length && startPeriod < start + len;
    }
}
