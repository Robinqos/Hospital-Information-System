package com.example.nisstyriapluspes.dto.referral;

import com.example.nisstyriapluspes.enums.ReferralUrgency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateReferralRequest(
        @NotNull Long examinationId,
        @NotNull Long examinationTypeId,
        @NotNull Long targetClinicId,
        @NotBlank @Size(max = 5000) String reason,
        @Size(max = 5000) String clinicalInformation,
        @NotNull ReferralUrgency urgency,
        LocalDate preferredDate,
        @NotEmpty List<Long> diagnosisIds
) {
}
