package com.example.Evidencije.service;
import com.example.Evidencije.dto.EvidencijaResult;
import com.example.Evidencije.dto.EvidencijaRow;
import com.example.Evidencije.entity.Client;
import com.example.Evidencije.entity.EquipmentItem;
import com.example.Evidencije.entity.InspectionRecord;
import com.example.Evidencije.parser.ExcelParser;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ExcelService {
    private final InspectionRecordService recordService;
    private final NotificationService notificationService;
    public ExcelService(InspectionRecordService recordService,
                        NotificationService notificationService) {
        this.recordService = recordService;
        this.notificationService = notificationService;
    }
    private Integer parseInt(String val) {
        try {
            return Integer.parseInt(val.trim());
        } catch (Exception e) { return null; }
    }

    private LocalDate parseDate(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }

        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy"),
                DateTimeFormatter.ofPattern("dd.MM.yyyy"),
                DateTimeFormatter.ofPattern("d.M.yyyy")
        );

        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(date.trim(), formatter);
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private InspectionRecord mapToEntity(EvidencijaResult parsed) {
        Client client =new Client();
        client.setName(parsed.getKlijent());
        InspectionRecord record=new InspectionRecord();
        record.setType(parsed.getNazivEvidencije());
        record.setClient(client);
        List<EquipmentItem> items=new ArrayList<>();
        for(EvidencijaRow row: parsed.getRows()) {
            EquipmentItem item = new EquipmentItem();
            item.setSerialNumber(parseInt(row.getRedniBr()));
            item.setEquipmentType(row.getParametri());
            item.setInspectionReportNumber(row.getBrojNalaza());
            item.setInspectionDate(parseDate(row.getDatumIspitivanja()));
            item.setNextInspectionDate(parseDate(row.getDatumSled()));
            item.setNote(row.getNapomena());
            item.setRecord(record);

            items.add(item);
        }
        List<EquipmentItem> latestItems = keepLatestItems(items);

        for (EquipmentItem item : latestItems) {
            item.setRecord(record);
        }

        record.setItems(latestItems);

        return record;
    }

    private List<EquipmentItem> keepLatestItems(List<EquipmentItem> items) {

        Map<String, EquipmentItem> latestItems = new LinkedHashMap<>();

        for (EquipmentItem item : items) {

            if (item.getEquipmentType() == null || item.getEquipmentType().isBlank()) {
                continue;
            }

            String key = item.getEquipmentType()
                    .trim()
                    .replaceAll("\\s+", " ")
                    .toUpperCase();

            EquipmentItem existing = latestItems.get(key);

            if (existing == null) {
                latestItems.put(key, item);
                continue;
            }

            if (item.getInspectionDate() != null &&
                    (existing.getInspectionDate() == null ||
                            item.getInspectionDate().isAfter(existing.getInspectionDate()))) {

                latestItems.put(key, item);
            }
        }

        return new ArrayList<>(latestItems.values());
    }

    public void processFile(MultipartFile file) {

        try {
            String filename = file.getOriginalFilename();

            Workbook workbook;

            if (filename != null && filename.toLowerCase().endsWith(".xls")) {
                workbook = new HSSFWorkbook(file.getInputStream());
            } else if (filename != null && filename.toLowerCase().endsWith(".xlsx")) {
                workbook = new XSSFWorkbook(file.getInputStream());
            } else {
                throw new RuntimeException("Unsupported file format: " + filename);
            }

            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);

                EvidencijaResult parsed = ExcelParser.parse(sheet);

                if (parsed.getNazivEvidencije() != null
                        && parsed.getNazivEvidencije().toUpperCase().contains("OBUKAMA")) {


                    Map<String, List<EvidencijaRow>> poFirmi = new LinkedHashMap<>();

                    for (EvidencijaRow row : parsed.getRows()) {
                        String firma = extractFirmaFromNapomena(row.getNapomena());
                        poFirmi.computeIfAbsent(firma, k -> new ArrayList<>()).add(row);
                    }

                    for (Map.Entry<String, List<EvidencijaRow>> entry : poFirmi.entrySet()) {

                        EvidencijaResult sub = new EvidencijaResult();
                        sub.setNazivEvidencije(parsed.getNazivEvidencije());
                        sub.setKlijent(entry.getKey());
                        sub.setRows(entry.getValue());

                        InspectionRecord record = mapToEntity(sub);
                        recordService.importFromExcel(record);
                    }

                } else {
                    InspectionRecord record = mapToEntity(parsed);
                    recordService.importFromExcel(record);
                }
            }

            notificationService.deleteAll();
            notificationService.generateNotifications();

            workbook.close();

        } catch (Exception e) {
            throw new RuntimeException("Error processing Excel", e);
        }
    }

    public void regenerateNotifications() {
        notificationService.deleteAll();
        notificationService.generateNotifications();
    }

    private String extractFirmaFromNapomena(String napomena) {
        if (napomena == null || napomena.isBlank()) {
            return "Nepoznata firma";
        }

        String[] parts = napomena.split("\\|");

        for (String part : parts) {
            String trimmed = part.trim();

            if (trimmed.startsWith("Firma:")) {
                String firma = trimmed.replace("Firma:", "").trim();

                if (!firma.isBlank()) {
                    return firma;
                }
            }
        }

        return "Nepoznata firma";
    }
}