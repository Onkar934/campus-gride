package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "buildings")
public class Building extends BaseEntity {
    @Column(nullable = false, unique = true, length = 10)
    private String code;
    @Column(nullable = false, length = 80)
    private String name;
}
