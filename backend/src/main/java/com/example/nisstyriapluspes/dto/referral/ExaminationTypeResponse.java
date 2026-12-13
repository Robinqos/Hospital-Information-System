package com.example.nisstyriapluspes.dto.referral;

public record ExaminationTypeResponse(
        Long id,
        String code,
        String name,
        String category,
        Long defaultClinicId,
        String defaultClinicName
) {
}
