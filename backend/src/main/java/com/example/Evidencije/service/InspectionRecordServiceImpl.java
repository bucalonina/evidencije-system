package com.example.Evidencije.service;

import com.example.Evidencije.entity.Client;
import com.example.Evidencije.entity.EquipmentItem;
import com.example.Evidencije.entity.InspectionRecord;
import com.example.Evidencije.repository.ClientRepository;
import com.example.Evidencije.repository.InspectionRecordRepository;
import org.springframework.stereotype.Service;

import com.example.Evidencije.dto.InspectionRecordDto;
import java.util.stream.Collectors;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class InspectionRecordServiceImpl implements InspectionRecordService {

    private final InspectionRecordRepository recordRepository;
    private final ClientRepository clientRepository;
    private final NotificationService notificationService;

    public InspectionRecordServiceImpl(InspectionRecordRepository recordRepository,
                                       ClientRepository clientRepository,
                                       NotificationService notificationService) {
        this.recordRepository = recordRepository;
        this.clientRepository = clientRepository;
        this.notificationService = notificationService;
    }

    // CREATE
    @Override
    public InspectionRecord create(Long clientId, InspectionRecord record) {

        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new RuntimeException("Client not found"));

        record.setClient(client);

        return recordRepository.save(record);
    }

    @Override
    public InspectionRecord createWithoutClient(InspectionRecord record) {
        return recordRepository.save(record);
    }

    // GET ALL
    @Override
    public List<InspectionRecord> getAll() {
        return recordRepository.findAll();
    }

    // DELETE
    @Override
    public void delete(Long id) {
        recordRepository.deleteById(id);

        notificationService.deleteAll();
        notificationService.generateNotifications();
    }

    @Override
    public void deleteForClient(Long clientId, Long recordId) {

        InspectionRecord record = recordRepository.findById(recordId)
                .orElseThrow(() -> new RuntimeException("Evidencija nije pronađena"));

        if (record.getClient() == null || !record.getClient().getId().equals(clientId)) {
            throw new RuntimeException("Ova evidencija ne pripada izabranom klijentu");
        }

        recordRepository.delete(record);

        notificationService.deleteAll();
        notificationService.generateNotifications();
    }


    // IMPORT FROM EXCEL (UPSERT LOGIKA)

    @Override
    public InspectionRecord importFromExcel(InspectionRecord incomingRecord) {

        // 1. FIND OR CREATE CLIENT (po imenu)
        Client client = clientRepository.findByName(incomingRecord.getClient().getName())
                .orElseGet(() -> clientRepository.save(incomingRecord.getClient()));

        incomingRecord.setClient(client);

        // 2. PROVERA POSTOJECE EVIDENCIJE
        InspectionRecord existing = recordRepository
                .findByClientAndType(client, incomingRecord.getType())
                .orElse(null);

        // 3. NOVA EVIDENCIJA
        if (existing == null) {

            if (incomingRecord.getItems() != null) {
                for (EquipmentItem item : incomingRecord.getItems()) {
                    item.setRecord(incomingRecord);
                }
            }

            return recordRepository.save(incomingRecord);
        }

        // 4. POSTOJECA EVIDENCIJA - ZAMENI STAVKE
        if (existing.getItems() == null) {
            existing.setItems(new ArrayList<>());
        } else {
            existing.getItems().clear();
        }

        if (incomingRecord.getItems() != null) {
            for (EquipmentItem item : incomingRecord.getItems()) {
                item.setRecord(existing);
                existing.getItems().add(item);
            }
        }

        return recordRepository.save(existing);
    }

    @Override
    public List<InspectionRecord> getAllRecords() {
        return recordRepository.findAll();
    }

    @Override
    public List<InspectionRecordDto> getByClient(Long clientId) {

        return recordRepository.findByClientId(clientId)
                .stream()
                .map(r -> new InspectionRecordDto(
                        r.getId(),
                        r.getType(),
                        r.getClient().getId(),
                        r.getClient().getName(),
                        r.getItems() != null ? r.getItems().size() : 0
                ))
                .collect(Collectors.toList());
    }


    // NOTIFIKACIJE (3 i 6 meseci pre isteka)

    public List<EquipmentItem> getUpcomingNotifications() {

        List<InspectionRecord> records = recordRepository.findAll();
        List<EquipmentItem> result = new ArrayList<>();

        LocalDate today = LocalDate.now();

        for (InspectionRecord record : records) {
            if (record.getItems() == null) continue;

            for (EquipmentItem item : record.getItems()) {
                LocalDate next = item.getNextInspectionDate();
                if (next == null) continue;

                // 6 meseci pre isteka
                if (!today.isAfter(next.minusMonths(6)) &&
                        today.isBefore(next.minusMonths(3))) {
                    result.add(item);
                }

                // 3 meseca pre isteka
                if (!today.isAfter(next.minusMonths(3)) &&
                        today.isBefore(next)) {
                    result.add(item);
                }
            }
        }

        return result;
    }
}