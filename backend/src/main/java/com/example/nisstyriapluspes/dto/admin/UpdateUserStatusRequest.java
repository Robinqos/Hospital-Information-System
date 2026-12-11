package com.example.nisstyriapluspes.dto.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(

        @NotNull
        Boolean enabled

) {
}