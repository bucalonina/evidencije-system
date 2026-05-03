package com.example.Evidencije.service;
import com.example.Evidencije.dto.InspectionRecordDto;
import com.example.Evidencije.entity.InspectionRecord;
import java.util.List;
public interface InspectionRecordService {
    InspectionRecord createWithoutClient(InspectionRecord record);
    InspectionRecord create(Long clientId, InspectionRecord record);
    List<InspectionRecord> getAll();
    InspectionRecord importFromExcel(InspectionRecord record);
    void delete(Long id);
    void deleteForClient(Long clientId, Long recordId);
    List<InspectionRecordDto> getByClient(Long clientId);
    List<InspectionRecord> getAllRecords();
}