package com.example.nisstyriapluspes.dto.admin;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateUserRequest(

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
        @Size(min = 3, max = 50)
        String username,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotBlank
        String role,

        @NotNull
        Boolean enabled

) {
}