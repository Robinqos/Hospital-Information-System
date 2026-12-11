package com.example.nisstyriapluspes.dto.auth;

public record RegisterResponse(
        Long id,
        String username,
        String role
) {
}