package com.example.nisstyriapluspes.dto.admin;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record UpdateUserRequest(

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

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @Size(max = 30)
        String phone,

        String address,

        @NotBlank
        String role

) {
}