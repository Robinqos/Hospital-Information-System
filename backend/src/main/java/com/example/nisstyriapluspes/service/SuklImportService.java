package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.entity.AtcGroup;
import com.example.nisstyriapluspes.entity.Medication;
import com.example.nisstyriapluspes.repository.AtcGroupRepository;
import com.example.nisstyriapluspes.repository.MedicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class SuklImportService {

    private final AtcGroupRepository atcGroupRepository;
    private final MedicationRepository medicationRepository;

    public SuklImportService(AtcGroupRepository atcGroupRepository, MedicationRepository medicationRepository) {
        this.atcGroupRepository = atcGroupRepository;
        this.medicationRepository = medicationRepository;
    }

    @Transactional
    public int importAtcCsv(InputStream inputStream) throws IOException {
        List<Map<String, String>> rows = parseCsv(inputStream);
        Map<String, AtcGroup> existing = new HashMap<>();
        atcGroupRepository.findAll().forEach(g -> existing.put(g.getCode(), g));

        List<AtcGroup> toSave = new ArrayList<>(rows.size());
        for (Map<String, String> row : rows) {
            String code = clean(row.get("Expr1"));
            if (code.isEmpty() || "?".equals(code)) continue;

            AtcGroup group = existing.getOrDefault(code, new AtcGroup());
            group.setCode(code);
            group.setLevel(resolveAtcLevel(code));
            group.setParentCode(resolveParentCode(code));
            group.setNameEn(clean(row.get("Expr2")));
            group.setNameSk(clean(row.get("Expr3")));
            group.setExternalId(parseDecimalInt(row.get("atc_id")));
            group.setActive(clean(row.get("aktiv")).startsWith("1"));
            toSave.add(group);
        }

        atcGroupRepository.saveAll(toSave);
        return toSave.size();
    }

    @Transactional
    public int importMedicationsCsv(InputStream inputStream) throws IOException {
        List<Map<String, String>> rows = parseCsv(inputStream);
        Map<String, Medication> existing = new HashMap<>();
        medicationRepository.findAll().forEach(m -> existing.put(m.getSuklCode(), m));

        List<Medication> buffer = new ArrayList<>(1000);
        int total = 0;

        for (Map<String, String> row : rows) {
            String suklCode = clean(row.get("ŠÚKL kód"));
            if (suklCode.isEmpty()) continue;

            String atcCode = clean(row.get("ATC kód"));
            if ("?".equals(atcCode) || atcCode.isEmpty()) {
                atcCode = null;
            }

            Medication med = existing.getOrDefault(suklCode, new Medication());
            med.setSuklCode(suklCode);
            med.setName(clean(row.get("Názov")));
            med.setSupplement(clean(row.get("Doplnok")));
            med.setAtcCode(atcCode);
            med.setAtcNameSk(clean(row.get("atc_nazov_sk")));
            med.setIndicationGroup(clean(row.get("Indikačná skupina")));
            med.setDispensingMode(clean(row.get("Výdaj")));
            med.setStrength(clean(row.get("lie_sila")));
            med.setPackageQuantity(parseDecimalInt(row.get("lie_balenie")));
            med.setFormCode(clean(row.get("form_kod")));
            med.setActive(true);

            buffer.add(med);
            if (buffer.size() >= 1000) {
                medicationRepository.saveAll(buffer);
                total += buffer.size();
                buffer.clear();
            }
        }

        if (!buffer.isEmpty()) {
            medicationRepository.saveAll(buffer);
            total += buffer.size();
        }
        return total;
    }

    private List<Map<String, String>> parseCsv(InputStream inputStream) throws IOException {
        List<List<String>> records = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            List<String> currentRow = new ArrayList<>();
            StringBuilder field = new StringBuilder();
            boolean inQuotes = false;
            int ch;

            while ((ch = reader.read()) != -1) {
                char c = (char) ch;
                if (c == '\uFEFF') continue; // BOM

                if (inQuotes) {
                    if (c == '"') {
                        reader.mark(1);
                        int next = reader.read();
                        if (next == '"') {
                            field.append('"');
                        } else {
                            inQuotes = false;
                            if (next != -1) reader.reset();
                        }
                    } else {
                        field.append(c);
                    }
                } else {
                    if (c == '"') {
                        inQuotes = true;
                    } else if (c == ';') {
                        currentRow.add(field.toString());
                        field.setLength(0);
                    } else if (c == '\n' || c == '\r') {
                        if (c == '\r') {
                            reader.mark(1);
                            int next = reader.read();
                            if (next != '\n' && next != -1) reader.reset();
                        }
                        currentRow.add(field.toString());
                        field.setLength(0);
                        if (!(currentRow.size() == 1 && currentRow.getFirst().isEmpty())) {
                            records.add(currentRow);
                        }
                        currentRow = new ArrayList<>();
                    } else {
                        field.append(c);
                    }
                }
            }
            if (!field.isEmpty() || !currentRow.isEmpty()) {
                currentRow.add(field.toString());
                records.add(currentRow);
            }
        }

        if (records.isEmpty()) return List.of();
        List<String> headers = records.getFirst();
        List<Map<String, String>> result = new ArrayList<>(records.size() - 1);

        for (int i = 1; i < records.size(); i++) {
            List<String> values = records.get(i);
            Map<String, String> map = new HashMap<>();
            for (int j = 0; j < headers.size(); j++) {
                map.put(headers.get(j).trim(), j < values.size() ? values.get(j) : "");
            }
            result.add(map);
        }
        return result;
    }

    private short resolveAtcLevel(String code) {
        return switch (code.length()) {
            case 1 -> 1;
            case 3 -> 2;
            case 4 -> 3;
            case 5 -> 4;
            default -> 5;
        };
    }

    private String resolveParentCode(String code) {
        return switch (code.length()) {
            case 3 -> code.substring(0, 1);
            case 4 -> code.substring(0, 3);
            case 5 -> code.substring(0, 4);
            case 7 -> code.substring(0, 5);
            default -> null;
        };
    }

    private Integer parseDecimalInt(String val) {
        String c = clean(val);
        if (c.isEmpty() || "?".equals(c)) return null;
        try {
            return (int) Double.parseDouble(c);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String clean(String val) {
        if (val == null) return "";
        return val.replaceAll("\\s+", " ").trim();
    }
}

