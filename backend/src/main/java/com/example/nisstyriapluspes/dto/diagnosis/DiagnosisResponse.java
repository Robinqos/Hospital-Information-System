package com.example.nisstyriapluspes.dto.diagnosis;

public record DiagnosisResponse(
        Long id,
        String code,
        String name,
        String chapterCode,
        String chapterName,
        String parentCode,
        String nodeType,
        boolean selectable
) {
}
