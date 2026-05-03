package com.example.Evidencije.dto;

import com.example.Evidencije.entity.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
public class NotificationDto {

    private Long id;
    private String message;
    private NotificationType type;
    private LocalDate createdAt;
    private String clientName;
    private String recordType;
    private Integer serialNumber;
    private String parameters;
    private String reportNumber;
    private LocalDate inspectionDate;
    private LocalDate nextInspectionDate;
    private String note;
}