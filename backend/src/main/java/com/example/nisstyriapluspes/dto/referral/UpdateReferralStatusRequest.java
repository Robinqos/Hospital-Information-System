package com.example.nisstyriapluspes.dto.referral;

import com.example.nisstyriapluspes.enums.ReferralStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateReferralStatusRequest(
        @NotNull ReferralStatus status
) {
}
