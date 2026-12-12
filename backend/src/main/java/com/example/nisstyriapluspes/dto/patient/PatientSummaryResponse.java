package com.example.nisstyriapluspes.dto.patient;

import java.time.LocalDate;

public record PatientSummaryResponse(
        Long id,
        Long recordId,
        String recordNumber,
        String firstName,
        String lastName,
        String personalNumber,
        LocalDate birthDate,
        String phone,
        String email,
        String insuranceCompany,
        String allergies,
        String primaryDoctorName
) {
}
