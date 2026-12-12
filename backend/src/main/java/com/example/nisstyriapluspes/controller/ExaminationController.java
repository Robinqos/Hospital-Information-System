package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.examination.ExaminationResponse;
import com.example.nisstyriapluspes.dto.examination.UpdateExaminationRequest;
import com.example.nisstyriapluspes.enums.ExaminationStatus;
import com.example.nisstyriapluspes.service.ExaminationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/examinations")
public class ExaminationController {

    private final ExaminationService examinationService;

    public ExaminationController(ExaminationService examinationService) {
        this.examinationService = examinationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public PagedModel<ExaminationResponse> getExaminations(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) ExaminationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {
        Page<ExaminationResponse> examinations =
                examinationService.getExaminations(
                        search,
                        status,
                        page,
                        size,
                        authentication.getName()
                );

        return new PagedModel<>(examinations);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ExaminationResponse getExamination(
            @PathVariable("id") Long id,
            Authentication authentication
    ) {
        return examinationService.getExamination(
                id,
                authentication.getName()
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DOCTOR')")
    public ExaminationResponse updateExamination(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateExaminationRequest request,
            Authentication authentication
    ) {
        return examinationService.updateExamination(
                id,
                request,
                authentication.getName()
        );
    }
}
