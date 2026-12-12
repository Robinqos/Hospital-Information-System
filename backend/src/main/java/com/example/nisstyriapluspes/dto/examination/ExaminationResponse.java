package com.example.nisstyriapluspes.dto.examination;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;

import java.time.Instant;
import java.util.List;

public record ExaminationResponse(
        Long id,
        Long patientId,
        Long patientRecordId,
        String recordNumber,
        String patientFirstName,
        String patientLastName,
        String patientPersonalNumber,
        Long doctorId,
        String doctorName,
        String clinicName,
        Instant examinedAt,
        String description,
        String finding,
        String status,
        List<DiagnosisResponse> diagnoses
) {
}
