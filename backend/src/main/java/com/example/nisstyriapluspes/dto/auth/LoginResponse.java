package com.example.nisstyriapluspes.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginResponse(
        String token,
        String username,
        String role
) {
    public static record LoginRequest(

            @NotBlank
            String username,

            @NotBlank
            String password

    ) {
    }
}