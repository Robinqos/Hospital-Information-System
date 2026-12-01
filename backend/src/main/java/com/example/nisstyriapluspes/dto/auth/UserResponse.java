package com.example.nisstyriapluspes.dto.auth;

public record UserResponse(
        Long id,
        String username,
        String firstName,
        String lastName,
        String role
) {
}