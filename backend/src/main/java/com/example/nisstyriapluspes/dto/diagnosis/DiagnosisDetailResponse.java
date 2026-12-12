package com.example.nisstyriapluspes.dto.diagnosis;

import java.util.List;

public record DiagnosisDetailResponse(
        DiagnosisResponse diagnosis,
        List<DiagnosisResponse> breadcrumbs,
        List<DiagnosisResponse> children
) {
}
