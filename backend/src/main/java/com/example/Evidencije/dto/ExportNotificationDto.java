package com.example.Evidencije.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExportNotificationDto {
    private String clientName;
    private String parameters;
    private String nextInspectionDate;
}