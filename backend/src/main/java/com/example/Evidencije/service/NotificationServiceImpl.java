package com.example.Evidencije.service;

import com.example.Evidencije.dto.ExportNotificationDto;
import com.example.Evidencije.dto.NotificationDto;
import com.example.Evidencije.entity.*;
import com.example.Evidencije.repository.NotificationRepository;
import com.example.Evidencije.repository.InspectionRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final InspectionRecordRepository recordRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   InspectionRecordRepository recordRepository) {
        this.notificationRepository = notificationRepository;
        this.recordRepository = recordRepository;
    }

    // 🔥 GENERISANJE NOTIFIKACIJA
    @Override
    @Transactional
    public void generateNotifications() {

        List<InspectionRecord> records = recordRepository.findAll();
        LocalDate today = LocalDate.now();

        for (InspectionRecord record : records) {
            String recordType = record.getType() == null
                    ? ""
                    : record.getType().toUpperCase();

            if (record.getItems() == null) continue;

            for (EquipmentItem item : record.getItems()) {

                // 🔥 NOVA LOGIKA ZA ZAPOSLENE
                if (recordType.contains("ZAPOSLENIMA")) {

                    LocalDate nextDate = item.getNextInspectionDate();
                    if (nextDate == null) continue;

                    long days = ChronoUnit.DAYS.between(LocalDate.now(), nextDate);

                    String type;

                    if (days < 0) {
                        type = "RED";
                    } else if (days <= 30) {
                        type = "ORANGE";
                    } else if (days <= 60) {
                        type = "YELLOW";
                    } else {
                        continue;
                    }

                    String message =
                            "Zaposleni: " + item.getEquipmentType() +
                                    " | Evidencija: " + record.getType() +
                                    " | Klijent: " + record.getClient().getName() +
                                    " | Sledeći pregled: " + nextDate;

                    Notification notification = new Notification();
                    notification.setCreatedAt(LocalDate.now());
                    notification.setItem(item);
                    notification.setType(NotificationType.valueOf(type));
                    notification.setMessage(safeMessage(message)); // ✅ KLJUČNA IZMENA

                    notificationRepository.save(notification);

                    continue;
                }

                if (recordType.contains("OBUKAMA")) {

                    LocalDate nextDate = item.getNextInspectionDate();
                    if (nextDate == null) continue;

                    long days = ChronoUnit.DAYS.between(LocalDate.now(), nextDate);

                    NotificationType type;

                    if (days < 0) {
                        type = NotificationType.RED;
                    } else if (days <= 60) {
                        type = NotificationType.YELLOW;
                    } else {
                        continue;
                    }

                    String message =
                            "Obuka: " + item.getEquipmentType() +
                                    " | Klijent: " + record.getClient().getName() +
                                    " | Provera znanja: " + nextDate;

                    Notification notification = new Notification();
                    notification.setCreatedAt(LocalDate.now());
                    notification.setItem(item);
                    notification.setType(type);
                    notification.setMessage(safeMessage(message));

                    notificationRepository.save(notification);

                    continue;
                }

                // 🔥 STARA LOGIKA (oprema / radna okolina)

                if (item.getNextInspectionDate() == null) continue;

                long months = ChronoUnit.MONTHS.between(today, item.getNextInspectionDate());

                Notification notification = new Notification();
                notification.setItem(item);
                notification.setCreatedAt(today);

                if (item.getNextInspectionDate().isBefore(today) || months < 1) {
                    notification.setType(NotificationType.RED);
                    notification.setMessage("Ispitivanje ističe za manje od 1 mesec");
                }
                else if (months < 6 && months >= 1) {
                    notification.setType(NotificationType.ORANGE);
                    notification.setMessage("Ispitivanje ističe za manje od 6 meseci");
                }
                else if (months <= 12 && months >= 6) {
                    notification.setType(NotificationType.YELLOW);
                    notification.setMessage("Ispitivanje ističe za manje od 12 meseci");
                }
                else continue;

                notificationRepository.save(notification);
            }
        }
    }

    // ❌ brisanje svih
    @Override
    @Transactional
    public void deleteAll() {
        notificationRepository.deleteAllInBatch();
    }

    // 📄 čitanje za frontend
    @Override
    public List<NotificationDto> getAll() {

        return notificationRepository.findAll()
                .stream()
                .map(n -> {

                    EquipmentItem item = n.getItem();
                    InspectionRecord record = item.getRecord();
                    Client client = record.getClient();

                    return new NotificationDto(
                            n.getId(),
                            n.getMessage(),
                            n.getType(),
                            n.getCreatedAt(),

                            client.getName(),
                            record.getType(),

                            item.getSerialNumber(),
                            item.getEquipmentType(),
                            item.getInspectionReportNumber(),
                            item.getInspectionDate(),
                            item.getNextInspectionDate(),
                            item.getNote()
                    );
                })
                .toList();
    }

    @Override
    public List<NotificationDto> getAllSorted(String sort) {

        List<NotificationDto> notifications = getAll();

        if (sort == null || sort.isBlank()) {
            return notifications;
        }

        return switch (sort.toLowerCase()) {

            case "expiry" -> notifications.stream()
                    .sorted(Comparator.comparing(
                            NotificationDto::getNextInspectionDate,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ))
                    .toList();

            case "color" -> notifications.stream()
                    .sorted(Comparator.comparingInt(n -> {
                        if (n.getType() == null) return 99;

                        return switch (n.getType()) {
                            case RED -> 1;
                            case ORANGE -> 2;
                            case YELLOW -> 3;
                        };
                    }))
                    .toList();

            case "client" -> notifications.stream()
                    .sorted(Comparator.comparing(
                            NotificationDto::getClientName,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                    ))
                    .toList();

            default -> notifications;
        };
    }

    // 🔥 ZAŠTITA OD PREVELIKOG TEKSTA
    private String safeMessage(String message) {
        int MAX = 255;

        if (message == null) return "";

        if (message.length() <= MAX) {
            return message;
        }

        int lastSpace = message.lastIndexOf(" ", MAX);

        if (lastSpace > 50) {
            return message.substring(0, lastSpace) + "...";
        }

        return message.substring(0, MAX) + "...";
    }

    @Override
    public byte[] exportNotificationsToXls(List<ExportNotificationDto> rows) {
        try (org.apache.poi.hssf.usermodel.HSSFWorkbook workbook =
                     new org.apache.poi.hssf.usermodel.HSSFWorkbook()) {

            org.apache.poi.ss.usermodel.Sheet sheet =
                    workbook.createSheet("Obavestenja");

            int rowNum = 0;

            org.apache.poi.ss.usermodel.Row header = sheet.createRow(rowNum++);
            header.createCell(0).setCellValue("Ime klijenta");
            header.createCell(1).setCellValue("Parametar");
            header.createCell(2).setCellValue("Datum sledećeg ispitivanja");

            for (ExportNotificationDto n : rows) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(n.getClientName());
                row.createCell(1).setCellValue(n.getParameters());
                row.createCell(2).setCellValue(n.getNextInspectionDate());
            }

            sheet.autoSizeColumn(0);
            sheet.autoSizeColumn(1);
            sheet.autoSizeColumn(2);

            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            workbook.write(out);

            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error exporting filtered XLS", e);
        }
    }
}