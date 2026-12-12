package com.example.nisstyriapluspes.dto.patient;

import java.time.Instant;
import java.time.LocalDate;

public record PatientDetailResponse(
        Long id,
        Long personId,
        Long recordId,
        String recordNumber,
        Instant recordCreatedAt,
        String firstName,
        String lastName,
        String personalNumber,
        LocalDate birthDate,
        String email,
        String phone,
        String address,
        String insuranceCompany,
        String allergies,
        String recordNote,
        Long primaryDoctorId,
        String primaryDoctorName
) {
}
