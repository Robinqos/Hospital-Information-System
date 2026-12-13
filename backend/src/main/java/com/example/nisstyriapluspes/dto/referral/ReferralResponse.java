package com.example.nisstyriapluspes.dto.referral;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ReferralResponse(
        Long id,
        Long examinationId,
        Long patientId,
        String patientFirstName,
        String patientLastName,
        String recordNumber,
        Long requestingDoctorId,
        String requestingDoctorName,
        ExaminationTypeResponse examinationType,
        Long targetClinicId,
        String targetClinicName,
        String reason,
        String clinicalInformation,
        String urgency,
        LocalDate preferredDate,
        String status,
        Instant createdAt,
        List<DiagnosisResponse> diagnoses
) {
}
