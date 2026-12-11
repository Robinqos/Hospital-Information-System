package com.example.nisstyriapluspes.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(

        @NotBlank
        @Size(min = 8, max = 72)
        String password

) {
}