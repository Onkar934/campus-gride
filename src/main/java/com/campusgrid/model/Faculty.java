package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "faculty")
public class Faculty extends BaseEntity {
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 80)
    private String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Department department;
    private int maxPerDay = 5;
    private int maxPerWeek = 18;
}
