package com.example.Evidencije.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class InspectionRecordDto {

    private Long id;
    private String type;
    private Long clientId;
    private String clientName;
    private int itemsCount;
}