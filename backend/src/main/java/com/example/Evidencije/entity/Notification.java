package com.example.Evidencije.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "item_id", unique = true)
    private EquipmentItem item;

    // tekst koji će frontend prikazati
    private String message;

    // tip tj boja
    @Enumerated(EnumType.STRING)
    private NotificationType type;

    private LocalDate createdAt;
}