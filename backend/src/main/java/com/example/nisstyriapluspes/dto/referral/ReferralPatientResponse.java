package com.example.nisstyriapluspes.dto.referral;

import java.time.Instant;
import java.time.LocalDate;

public record ReferralPatientResponse(
        Long id,
        ExaminationTypeResponse examinationType,
        Long targetClinicId,
        String targetClinicName,
        String urgency,
        LocalDate preferredDate,
        String status,
        Instant createdAt
) {
}
