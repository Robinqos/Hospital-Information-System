package com.example.nisstyriapluspes.dto.prescription;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record CreatePrescriptionRequest(
        LocalDate validUntil,
        String note,
        @NotEmpty(message = "Recept musí obsahovať aspoň jeden liek")
        @Valid
        List<PrescriptionItemRequest> items
) {
    public record PrescriptionItemRequest(
            @NotNull(message = "Liek je povinný")
            Long medicationId,

            @NotBlank(message = "Dávkovanie je povinné")
            String dosage,

            @NotNull(message = "Počet balení je povinný")
            @Min(value = 1, message = "Počet balení musí byť aspoň 1")
            Integer packageCount,

            String instructions
    ) {}
}

