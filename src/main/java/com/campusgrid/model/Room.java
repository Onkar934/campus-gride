package com.campusgrid.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "rooms")
public class Room extends BaseEntity {
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 60)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private RoomType type;
    private int capacity;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Floor floor;
    /** Position on the 1000 x 560 floor plan canvas. */
    private int posX;
    private int posY;
    private int width;
    private int height;
}
