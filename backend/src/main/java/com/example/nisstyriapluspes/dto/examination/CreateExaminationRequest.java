package com.example.nisstyriapluspes.dto.examination;

import com.example.nisstyriapluspes.enums.ExaminationStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateExaminationRequest(

        @Size(max = 5000)
        String description,

        @Size(max = 5000)
        String finding,

        ExaminationStatus status,

        @NotEmpty
        List<Long> diagnosisIds
) {
}
