package com.example.Evidencije.repository;

import com.example.Evidencije.entity.Client;
import com.example.Evidencije.entity.InspectionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface InspectionRecordRepository extends JpaRepository<InspectionRecord, Long> {
    Optional<InspectionRecord> findByClientAndType(Client client, String type);
    List<InspectionRecord> findByClientId(Long clientId);
}