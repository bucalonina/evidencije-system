package com.example.Evidencije.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EvidencijaResult {
    private String nazivEvidencije;
    private String klijent;
    private List<EvidencijaRow> rows;
}
