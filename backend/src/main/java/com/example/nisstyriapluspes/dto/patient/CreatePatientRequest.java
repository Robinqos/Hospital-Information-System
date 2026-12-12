package com.example.nisstyriapluspes.dto.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePatientRequest(

        @NotBlank
        @Size(max = 100)
        String firstName,

        @NotBlank
        @Size(max = 100)
        String lastName,

        @Size(max = 11)
        String personalNumber,

        @PastOrPresent
        LocalDate birthDate,

        @Email
        @Size(max = 255)
        String email,

        @Size(max = 30)
        String phone,

        @Size(max = 1000)
        String address,

        @Size(max = 100)
        String insuranceCompany,

        @Size(max = 2000)
        String allergies,

        @Size(max = 2000)
        String recordNote,

        Long primaryDoctorId
) {
}
