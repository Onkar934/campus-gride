package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "timetables")
public class Timetable extends BaseEntity {
    @Column(nullable = false, length = 80)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12, columnDefinition = "varchar(12)")
    private TimetableStatus status = TimetableStatus.DRAFT;
    private LocalDateTime createdAt;
    @Column(length = 40)
    private String createdBy;
    private int placed;
    private int total;
    private int quality;
    private long tookMs;
}
