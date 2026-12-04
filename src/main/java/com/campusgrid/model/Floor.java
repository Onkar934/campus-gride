package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "floors", uniqueConstraints = @UniqueConstraint(columnNames = {"building_id", "level_no"}))
public class Floor extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Building building;
    @Column(name = "level_no")
    private int level;
    @Column(nullable = false, length = 60)
    private String name;
}
