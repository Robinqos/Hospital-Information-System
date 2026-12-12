package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.examination.CreateExaminationRequest;
import com.example.nisstyriapluspes.dto.examination.ExaminationResponse;
import com.example.nisstyriapluspes.dto.patient.CreatePatientRequest;
import com.example.nisstyriapluspes.dto.patient.DoctorOptionResponse;
import com.example.nisstyriapluspes.dto.patient.PatientDetailResponse;
import com.example.nisstyriapluspes.dto.patient.PatientSummaryResponse;
import com.example.nisstyriapluspes.dto.patient.UpdatePatientRequest;
import com.example.nisstyriapluspes.service.ExaminationService;
import com.example.nisstyriapluspes.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;
    private final ExaminationService examinationService;

    public PatientController(
            PatientService patientService,
            ExaminationService examinationService
    ) {
        this.patientService = patientService;
        this.examinationService = examinationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public PagedModel<PatientSummaryResponse> getPatients(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PatientSummaryResponse> patients = patientService.getPatients(
                search,
                page,
                size
        );
        return new PagedModel<>(patients);
    }

    @GetMapping("/doctors")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public List<DoctorOptionResponse> getDoctorOptions() {
        return patientService.getDoctorOptions();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public PatientDetailResponse getPatient(
            @PathVariable("id") Long id,
            Authentication authentication
    ) {
        return patientService.getPatient(id, authentication.getName());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<PatientDetailResponse> createPatient(
            @Valid @RequestBody CreatePatientRequest request,
            Authentication authentication
    ) {
        PatientDetailResponse created = patientService.createPatient(
                request,
                authentication.getName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public PatientDetailResponse updatePatient(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdatePatientRequest request,
            Authentication authentication
    ) {
        return patientService.updatePatient(
                id,
                request,
                authentication.getName()
        );
    }

    @GetMapping("/{patientId}/examinations")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public List<ExaminationResponse> getPatientExaminations(
            @PathVariable("patientId") Long patientId,
            Authentication authentication
    ) {
        return examinationService.getPatientExaminations(
                patientId,
                authentication.getName()
        );
    }

    @PostMapping("/{patientId}/examinations")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ExaminationResponse> createExamination(
            @PathVariable("patientId") Long patientId,
            @Valid @RequestBody CreateExaminationRequest request,
            Authentication authentication
    ) {
        ExaminationResponse created = examinationService.createExamination(
                patientId,
                request,
                authentication.getName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }
}
