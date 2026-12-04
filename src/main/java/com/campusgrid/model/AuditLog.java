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
@Table(name = "audit_log")
public class AuditLog extends BaseEntity {
    private LocalDateTime at;
    @Column(length = 40)
    private String username;
    @Column(length = 40)
    private String action;
    @Column(length = 300)
    private String detail;
}
