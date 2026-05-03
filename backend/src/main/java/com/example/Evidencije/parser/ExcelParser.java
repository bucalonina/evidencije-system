package com.example.Evidencije.parser;

import com.example.Evidencije.dto.EvidencijaResult;
import com.example.Evidencije.dto.EvidencijaRow;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;

import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ExcelParser {

    public static EvidencijaResult parse(Sheet sheet) {

        DataFormatter formatter = new DataFormatter();
        EvidencijaResult result = new EvidencijaResult();

        result.setNazivEvidencije(findEvidenceName(sheet, formatter));
        result.setKlijent(findClientName(sheet, formatter));

        String naziv = result.getNazivEvidencije().toUpperCase();

        if (naziv.contains("ZAPOSLENIMA")) {
            return parseZaposleni(sheet, formatter, result);
        }

        if (isObukeSheet(sheet, formatter)) {
            result.setNazivEvidencije("EVIDENCIJA O OBUKAMA ZAPOSLENIH");
            return parseObuke(sheet, formatter, result);
        }

        int headerRowIndex = findHeaderRow(sheet, formatter);

        List<EvidencijaRow> rows = new ArrayList<>();

        if (headerRowIndex == -1) {
            //System.out.println("Header row nije pronađen");
            result.setRows(rows);
            return result;
        }

        //System.out.println("Header row found: " + headerRowIndex);

        int emptyStreak = 0;

        for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {

            Row row = sheet.getRow(i);
            if (row == null) continue;

            String redniBroj = getCellValue(sheet, row.getCell(0), formatter).trim();

            if (!isNumber(redniBroj)) {
                emptyStreak++;

                if (emptyStreak >= 4) {
                    break;
                }

                continue;
            }

            emptyStreak = 0;

            EvidencijaRow er = new EvidencijaRow();

            er.setRedniBr(redniBroj);

            er.setParametri(readRange(sheet, row, 1, 3, formatter));
            er.setBrojNalaza(readRange(sheet, row, 4, 6, formatter));
            er.setDatumIspitivanja(readRange(sheet, row, 7, 8, formatter));
            er.setDatumSled(readRange(sheet, row, 9, 10, formatter));
            er.setNapomena(readRange(sheet, row, 11, 13, formatter));

            if (er.getParametri().isBlank()) {
                er.setParametri(getCellValue(sheet, row.getCell(1), formatter));
            }

            if (er.getBrojNalaza().isBlank()) {
                er.setBrojNalaza(getCellValue(sheet, row.getCell(2), formatter));
            }

            if (er.getDatumIspitivanja().isBlank()) {
                er.setDatumIspitivanja(getCellValue(sheet, row.getCell(3), formatter));
            }

            if (er.getDatumSled().isBlank()) {
                er.setDatumSled(getCellValue(sheet, row.getCell(4), formatter));
            }

            if (er.getNapomena().isBlank()) {
                er.setNapomena(getCellValue(sheet, row.getCell(5), formatter));
            }

            boolean hasUsefulData =
                    !er.getParametri().isBlank()
                            || !er.getBrojNalaza().isBlank()
                            || !er.getDatumIspitivanja().isBlank()
                            || !er.getDatumSled().isBlank()
                            || !er.getNapomena().isBlank();

            if (!hasUsefulData) {
                continue;
            }

            rows.add(er);
        }

        result.setRows(rows);

        //System.out.println("Parser rows: " + rows.size());

        return result;
    }

    private static EvidencijaResult parseZaposleni(
            Sheet sheet,
            DataFormatter formatter,
            EvidencijaResult result
    ) {

        List<EvidencijaRow> rows = new ArrayList<>();

        int headerRowIndex = findZaposleniHeaderRow(sheet, formatter);
        //System.out.println("HEADER ZAPOSLENI: " + headerRowIndex);

        if (headerRowIndex == -1) {
            result.setRows(rows);
            return result;
        }

        int emptyStreak = 0;

        for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String redniBroj = getCellValue(sheet, row.getCell(0), formatter).trim();

            if (!isNumber(redniBroj)) {
                emptyStreak++;

                if (emptyStreak >= 6) {
                    break;
                }

                continue;
            }

            emptyStreak = 0;

            String imeZaposlenog = getCellValue(sheet, row.getCell(1), formatter).trim();
            String radnoMesto = getCellValue(sheet, row.getCell(2), formatter).trim();

            String najboljiDatumIzvrsen = "";
            String najboljiDatumSledeci = "";
            String najboljiBrojIzvestaja = "";
            String najboljaOcena = "";
            String najboljeMere = "";

            LocalDate najkasnijiDatumIzvrsen = null;

            /*
             * Jedan zaposleni moze imati vise redova ispod sebe
             * citamo od trenutnog reda dok ne naidjemo na sledeci redni broj
             */
            for (int j = i; j <= sheet.getLastRowNum(); j++) {
                Row detailRow = sheet.getRow(j);
                if (detailRow == null) continue;

                if (j != i) {
                    String possibleNextSerial = getCellValue(sheet, detailRow.getCell(0), formatter).trim();

                    if (isNumber(possibleNextSerial)) {
                        break;
                    }
                }

                String datumIzvrsen = getCellValue(sheet, detailRow.getCell(5), formatter).trim();
                String datumSledeci = getCellValue(sheet, detailRow.getCell(6), formatter).trim();
                String brojIzvestaja = getCellValue(sheet, detailRow.getCell(7), formatter).trim();
                String ocena = getCellValue(sheet, detailRow.getCell(8), formatter).trim();
                String mere = getCellValue(sheet, detailRow.getCell(9), formatter).trim();

                LocalDate parsedDatumIzvrsen = parseDate(datumIzvrsen);

                if (parsedDatumIzvrsen != null &&
                        (najkasnijiDatumIzvrsen == null || parsedDatumIzvrsen.isAfter(najkasnijiDatumIzvrsen))) {

                    najkasnijiDatumIzvrsen = parsedDatumIzvrsen;

                    najboljiDatumIzvrsen = datumIzvrsen;
                    najboljiDatumSledeci = datumSledeci;
                    najboljiBrojIzvestaja = brojIzvestaja;
                    najboljaOcena = ocena;
                    najboljeMere = mere;
                }
            }

            EvidencijaRow er = new EvidencijaRow();

            er.setRedniBr(redniBroj);
            er.setParametri(imeZaposlenog + " - " + radnoMesto);
            er.setBrojNalaza(najboljiBrojIzvestaja);
            er.setDatumIspitivanja(najboljiDatumIzvrsen);
            er.setDatumSled(najboljiDatumSledeci);
            er.setNapomena(
                    (najboljaOcena == null ? "" : najboljaOcena)
                            + (najboljeMere == null || najboljeMere.isBlank() ? "" : " | " + najboljeMere)
            );

            if (!er.getParametri().isBlank() && !er.getDatumSled().isBlank()) {
                rows.add(er);
            }
        }

        result.setRows(rows);

        //System.out.println("Zaposleni parser rows: " + rows.size());

        return result;
    }

    private static EvidencijaResult parseObuke(
            Sheet sheet,
            DataFormatter formatter,
            EvidencijaResult result
    ) {
        List<EvidencijaRow> rows = new ArrayList<>();

        int headerRowIndex = -1;

        for (int i = 0; i <= Math.min(sheet.getLastRowNum(), 10); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter).toLowerCase();

            if (rowText.contains("ime i prezime")
                    && rowText.contains("radno mesto")
                    && rowText.contains("firma")
                    && rowText.contains("provera znanja")) {
                headerRowIndex = i;
                break;
            }
        }

        if (headerRowIndex == -1) {
            result.setRows(rows);
            return result;
        }

        String klijent = "";

        int emptyStreak = 0;

        for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String redniBroj = getCellValue(sheet, row.getCell(0), formatter).trim();
            String imePrezime = getCellValue(sheet, row.getCell(1), formatter).trim();
            String radnoMesto = getCellValue(sheet, row.getCell(2), formatter).trim();
            String firma = getCellValue(sheet, row.getCell(3), formatter).trim();
            String datumTeorijske = getCellValue(sheet, row.getCell(4), formatter).trim();
            String datumPrakticne = getCellValue(sheet, row.getCell(5), formatter).trim();
            String proveraZnanja = getCellValue(sheet, row.getCell(6), formatter).trim();

            if (!isNumber(redniBroj) && imePrezime.isBlank() && radnoMesto.isBlank()) {
                emptyStreak++;

                if (emptyStreak >= 8) {
                    break;
                }
                continue;
            }

            emptyStreak = 0;

            if (klijent.isBlank() && !firma.isBlank()) {
                klijent = firma;
            }

            if (imePrezime.isBlank() || proveraZnanja.isBlank()) {
                continue;
            }

            EvidencijaRow er = new EvidencijaRow();

            er.setParametri(imePrezime);
            er.setBrojNalaza("Teorijska: " + datumTeorijske + " | Praktična: " + datumPrakticne);
            er.setDatumIspitivanja(datumPrakticne);
            er.setDatumSled(proveraZnanja);
            er.setNapomena("Firma: " + firma + " | Radno mesto: " + radnoMesto);

            rows.add(er);
        }

        if (klijent.isBlank()) {
            klijent = "Nepoznata firma";
        }

        result.setKlijent(klijent);
        result.setRows(rows);

        //System.out.println("Obuke parser rows: " + rows.size());

        return result;
    }

    private static String findEvidenceName(Sheet sheet, DataFormatter formatter) {
        for (int i = 0; i <= Math.min(sheet.getLastRowNum(), 10); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter);

            if (rowText.toLowerCase().contains("evidencija")) {
                return rowText.trim();
            }
        }

        return "Nepoznata evidencija";
    }

    private static String findClientName(Sheet sheet, DataFormatter formatter) {
        for (int i = 0; i <= Math.min(sheet.getLastRowNum(), 12); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter);

            if (rowText.toLowerCase().contains("poslovno ime poslodavca")) {
                Row above = sheet.getRow(i - 1);

                if (above != null) {
                    String text = getRowText(sheet, above, formatter);

                    String[] parts = text.split("Vojvode|PIB|111");

                    if (parts.length > 0 && !parts[0].isBlank()) {
                        return parts[0].trim();
                    }

                    return text.trim();
                }
            }
        }

        return "Nepoznat klijent";
    }

    private static int findHeaderRow(Sheet sheet, DataFormatter formatter) {

        for (int i = 0; i <= sheet.getLastRowNum(); i++) {

            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter).toLowerCase();

            int score = 0;

            if (rowText.contains("redni")) score++;
            if (rowText.contains("broj")) score++;
            if (rowText.contains("datum")) score++;
            if (rowText.contains("napomena")) score++;
            if (rowText.contains("nalaz")) score++;
            if (rowText.contains("param") || rowText.contains("oprema")) score++;

            if (score >= 4) {
                return i;
            }
        }

        return -1;
    }

    private static int findZaposleniHeaderRow(Sheet sheet, DataFormatter formatter) {

        for (int i = 0; i <= sheet.getLastRowNum(); i++) {

            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter).toLowerCase();

            if (rowText.contains("ime i prezime zaposlenog")
                    && rowText.contains("naziv radnog mesta")
                    && rowText.contains("sledeći lekarski pregled")) {
                return i;
            }
        }

        return -1;
    }

    private static String readRange(Sheet sheet, Row row, int fromCol, int toCol, DataFormatter formatter) {
        StringBuilder sb = new StringBuilder();

        for (int c = fromCol; c <= toCol; c++) {
            Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            String value = getCellValue(sheet, cell, formatter).trim();

            if (!value.isBlank() && !sb.toString().contains(value)) {
                sb.append(value).append(" ");
            }
        }

        return sb.toString().trim();
    }

    private static String getRowText(Sheet sheet, Row row, DataFormatter formatter) {
        StringBuilder sb = new StringBuilder();

        for (int c = 0; c <= row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            String value = getCellValue(sheet, cell, formatter).trim();

            if (!value.isBlank() && !sb.toString().contains(value)) {
                sb.append(value).append(" ");
            }
        }

        return sb.toString().trim();
    }

    private static String getCellValue(Sheet sheet, Cell cell, DataFormatter formatter) {

        if (cell == null) return "";

        for (CellRangeAddress merged : sheet.getMergedRegions()) {
            if (merged.isInRange(cell.getRowIndex(), cell.getColumnIndex())) {

                Row firstRow = sheet.getRow(merged.getFirstRow());
                if (firstRow == null) return "";

                Cell firstCell = firstRow.getCell(merged.getFirstColumn());
                if (firstCell == null) return "";

                return formatter.formatCellValue(firstCell);
            }
        }

        return formatter.formatCellValue(cell);
    }

    private static boolean isNumber(String value) {
        if (value == null || value.isBlank()) return false;

        try {
            Double.parseDouble(value.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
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
                return LocalDate.parse(value.trim(), formatter);
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private static boolean isObukeSheet(Sheet sheet, DataFormatter formatter) {
        for (int i = 0; i <= Math.min(sheet.getLastRowNum(), 10); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String rowText = getRowText(sheet, row, formatter).toLowerCase();

            if (rowText.contains("ime i prezime")
                    && rowText.contains("radno mesto")
                    && rowText.contains("firma")
                    && rowText.contains("provera znanja")) {
                return true;
            }
        }

        return false;
    }
}