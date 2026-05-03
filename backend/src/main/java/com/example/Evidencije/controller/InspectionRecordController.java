package com.example.Evidencije.controller;

import com.example.Evidencije.dto.InspectionRecordDto;
import com.example.Evidencije.entity.InspectionRecord;
import com.example.Evidencije.service.InspectionRecordService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/records")
@CrossOrigin(origins = "*")
public class InspectionRecordController {

    private final InspectionRecordService service;

    public InspectionRecordController(InspectionRecordService service) {
        this.service = service;
    }

    @PostMapping
    public InspectionRecord create(@RequestBody InspectionRecord record) {
        return service.createWithoutClient(record);
    }

    // dodavanje evidencije za klijenta
    @PostMapping("/{clientId}")
    public InspectionRecord create(@PathVariable Long clientId,
                                   @RequestBody InspectionRecord record) {
        return service.create(clientId, record);
    }

    // sve evidencije
    @GetMapping
    public List<InspectionRecord> getAll() {
        return service.getAll();
    }

    // brisanje evidencije
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @DeleteMapping("/client/{clientId}/record/{recordId}")
    public void deleteForClient(@PathVariable Long clientId,
                                @PathVariable Long recordId) {
        service.deleteForClient(clientId, recordId);
    }



    @GetMapping("/client/{clientId}")
    public List<InspectionRecordDto> getByClient(@PathVariable Long clientId) {
        return service.getByClient(clientId);
    }
}
