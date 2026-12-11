package com.example.nisstyriapluspes.dto.admin;

import java.time.LocalDate;

public record AdminUserResponse(
        Long id,
        Long personId,
        String firstName,
        String lastName,
        String personalNumber,
        LocalDate birthDate,
        String email,
        String phone,
        String address,
        String username,
        String role,
        boolean enabled
) {
}