package com.example.nisstyriapluspes.dto.prescription;

import com.example.nisstyriapluspes.entity.Prescription;
import com.example.nisstyriapluspes.entity.PrescriptionMedication;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PrescriptionDto(
        Long id,
        Long examinationId,
        Instant issuedAt,
        LocalDate validUntil,
        String status,
        Instant dispensedAt,
        String note,
        List<PrescriptionItemDto> items
) {
    public record PrescriptionItemDto(
            MedicationDto medication,
            String dosage,
            Integer packageCount,
            String instructions
    ) {
        public static PrescriptionItemDto fromEntity(PrescriptionMedication pm) {
            return new PrescriptionItemDto(
                    MedicationDto.fromEntity(pm.getMedication()),
                    pm.getDosage(),
                    pm.getPackageCount(),
                    pm.getInstructions()
            );
        }
    }

    public static PrescriptionDto fromEntity(Prescription p) {
        return new PrescriptionDto(
                p.getId(),
                p.getExamination().getId(),
                p.getIssuedAt(),
                p.getValidUntil(),
                p.getStatus(),
                p.getDispensedAt(),
                p.getNote(),
                p.getItems().stream().map(PrescriptionItemDto::fromEntity).toList()
        );
    }
}

