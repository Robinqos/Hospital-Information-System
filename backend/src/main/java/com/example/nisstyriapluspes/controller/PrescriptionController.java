package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.prescription.CreatePrescriptionRequest;
import com.example.nisstyriapluspes.dto.prescription.MedicationDto;
import com.example.nisstyriapluspes.dto.prescription.PrescriptionDto;
import com.example.nisstyriapluspes.service.PrescriptionService;
import com.example.nisstyriapluspes.service.SuklImportService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final SuklImportService suklImportService;

    public PrescriptionController(PrescriptionService prescriptionService, SuklImportService suklImportService) {
        this.prescriptionService = prescriptionService;
        this.suklImportService = suklImportService;
    }

    @GetMapping("/examinations/{examinationId}/prescriptions")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'PHARMACIST')")
    public List<PrescriptionDto> getExaminationPrescriptions(@PathVariable Long examinationId) {
        return prescriptionService.getByExamination(examinationId);
    }

    @PostMapping("/examinations/{examinationId}/prescriptions")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<PrescriptionDto> createPrescription(
            @PathVariable Long examinationId,
            @Valid @RequestBody CreatePrescriptionRequest request) {
        PrescriptionDto created = prescriptionService.create(examinationId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/prescriptions")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'PHARMACIST', 'ADMIN')")
    public List<PrescriptionDto> getRecentPrescriptions() {
        return prescriptionService.getRecent();
    }

    @GetMapping("/patient-records/{patientRecordId}/prescriptions")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT')")
    public List<PrescriptionDto> getPatientRecordPrescriptions(@PathVariable Long patientRecordId) {
        return prescriptionService.getByPatientRecord(patientRecordId);
    }

    @PostMapping("/admin/catalogues/atc")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Integer>> importAtc(@RequestParam("file") MultipartFile file) throws IOException {
        int count = suklImportService.importAtcCsv(file.getInputStream());
        return ResponseEntity.ok(Map.of("imported", count));
    }

    @PostMapping("/admin/catalogues/medications")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Integer>> importMedications(@RequestParam("file") MultipartFile file) throws IOException {
        int count = suklImportService.importMedicationsCsv(file.getInputStream());
        return ResponseEntity.ok(Map.of("imported", count));
    }

    @GetMapping("/medications")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'PHARMACIST', 'ADMIN')")
    public Page<MedicationDto> searchMedications(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean inStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return prescriptionService.searchMedications(q, inStockOnly, PageRequest.of(page, Math.min(size, 50)));
    }

    @PatchMapping("/medications/{medicationId}/stock")
    @PreAuthorize("hasAnyRole('PHARMACIST', 'ADMIN')")
    public MedicationDto adjustMedicationStock(
            @PathVariable Long medicationId,
            @RequestBody Map<String, Integer> body) {
        int delta = body.getOrDefault("delta", 0);
        return prescriptionService.updateStock(medicationId, delta);
    }

    @PostMapping("/prescriptions/{prescriptionId}/dispense")
    @PreAuthorize("hasRole('PHARMACIST')")
    public PrescriptionDto dispensePrescription(@PathVariable Long prescriptionId) {
        return prescriptionService.dispensePrescription(prescriptionId);
    }

    @GetMapping("/prescriptions/my")
    @PreAuthorize("hasRole('PATIENT')")
    public List<PrescriptionDto> getMyPrescriptions(Principal principal) {
        return prescriptionService.getMyPrescriptions(principal.getName());
    }
}

