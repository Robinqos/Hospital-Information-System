package com.example.nisstyriapluspes.dto.prescription;

import com.example.nisstyriapluspes.entity.Medication;

public record MedicationDto(
        Long id,
        String suklCode,
        String name,
        String supplement,
        String atcCode,
        String atcNameSk,
        String indicationGroup,
        String dispensingMode,
        String strength,
        Integer packageQuantity,
        String formCode,
        Integer stockQuantity
) {
    public static MedicationDto fromEntity(Medication m) {
        return new MedicationDto(
                m.getId(), m.getSuklCode(), m.getName(), m.getSupplement(),
                m.getAtcCode(), m.getAtcNameSk(), m.getIndicationGroup(),
                m.getDispensingMode(), m.getStrength(), m.getPackageQuantity(),
                m.getFormCode(), m.getStockQuantity() != null ? m.getStockQuantity() : 0
        );
    }
}

