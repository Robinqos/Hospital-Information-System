package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisDetailResponse;
import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;
import com.example.nisstyriapluspes.service.DiagnosisService;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/diagnoses")
@PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    public DiagnosisController(DiagnosisService diagnosisService) {
        this.diagnosisService = diagnosisService;
    }

    @GetMapping("/chapters")
    public List<DiagnosisResponse> getChapters() {
        return diagnosisService.getChapters();
    }

    @GetMapping("/children")
    public List<DiagnosisResponse> getChildren(
            @RequestParam("parentCode") String parentCode
    ) {
        return diagnosisService.getChildren(parentCode);
    }

    @GetMapping
    public PagedModel<DiagnosisResponse> search(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "chapterCode", required = false) String chapterCode,
            @RequestParam(value = "selectableOnly", defaultValue = "false") boolean selectableOnly,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        Page<DiagnosisResponse> result = diagnosisService.search(
                query,
                chapterCode,
                selectableOnly,
                page,
                size
        );

        return new PagedModel<>(result);
    }

    @GetMapping("/{id}")
    public DiagnosisDetailResponse getById(@PathVariable("id") Long id) {
        return diagnosisService.getById(id);
    }
}
