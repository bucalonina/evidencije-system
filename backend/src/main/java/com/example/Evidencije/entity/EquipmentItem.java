package com.example.Evidencije.entity;
import jakarta.persistence.*;
import lombok.*; import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer serialNumber; // sada znaci: ispitivani parametri (NE oprema)
    private String equipmentType; // broj stručnog nalaza / izvestaja
    private String inspectionReportNumber;
    private LocalDate inspectionDate;
    private LocalDate nextInspectionDate;
    private String note;

    @ManyToOne
    @JoinColumn(name = "record_id")
    private InspectionRecord record;

    @OneToOne(mappedBy = "item", cascade = CascadeType.ALL, orphanRemoval = true)
    private Notification notification;
}