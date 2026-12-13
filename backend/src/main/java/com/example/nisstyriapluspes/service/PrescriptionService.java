package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.prescription.CreatePrescriptionRequest;
import com.example.nisstyriapluspes.dto.prescription.MedicationDto;
import com.example.nisstyriapluspes.dto.prescription.PrescriptionDto;
import com.example.nisstyriapluspes.entity.*;
import com.example.nisstyriapluspes.repository.ExaminationRepository;
import com.example.nisstyriapluspes.repository.MedicationRepository;
import com.example.nisstyriapluspes.repository.PrescriptionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final ExaminationRepository examinationRepository;
    private final MedicationRepository medicationRepository;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            ExaminationRepository examinationRepository,
            MedicationRepository medicationRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.examinationRepository = examinationRepository;
        this.medicationRepository = medicationRepository;
    }

    @Transactional(readOnly = true)
    public Page<MedicationDto> searchMedications(String query, Pageable pageable) {
        if (query == null || query.trim().length() < 2) {
            return Page.empty(pageable);
        }
        return medicationRepository.searchActive(query.trim(), pageable)
                .map(MedicationDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<PrescriptionDto> getByExamination(Long examinationId) {
        return prescriptionRepository.findByExaminationIdOrderByIssuedAtDesc(examinationId)
                .stream()
                .map(PrescriptionDto::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PrescriptionDto> getByPatientRecord(Long patientRecordId) {
        return prescriptionRepository.findByExaminationPatientRecordIdOrderByIssuedAtDesc(patientRecordId)
                .stream()
                .map(PrescriptionDto::fromEntity)
                .toList();
    }

    @Transactional
    public PrescriptionDto create(Long examinationId, CreatePrescriptionRequest request) {
        Examination examination = examinationRepository.findById(examinationId)
                .orElseThrow(() -> new EntityNotFoundException("Vyšetrenie nebolo nájdené."));

        LocalDate validUntil = request.validUntil() != null ? request.validUntil() : LocalDate.now().plusDays(7);
        if (validUntil.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Dátum platnosti receptu nemôže byť v minulosti.");
        }

        Prescription prescription = new Prescription();
        prescription.setExamination(examination);
        prescription.setIssuedAt(Instant.now());
        prescription.setValidUntil(validUntil);
        prescription.setNote(request.note());

        Set<Long> addedMedicationIds = new HashSet<>();
        for (CreatePrescriptionRequest.PrescriptionItemRequest itemReq : request.items()) {
            if (!addedMedicationIds.add(itemReq.medicationId())) {
                throw new IllegalArgumentException("Ten istý liek nemôže byť na jednom recepte dvakrát. Zvýšte počet balení.");
            }

            Medication medication = medicationRepository.findById(itemReq.medicationId())
                    .orElseThrow(() -> new EntityNotFoundException("Liek nebol nájdený: " + itemReq.medicationId()));

            PrescriptionMedication item = new PrescriptionMedication();
            item.setId(new PrescriptionMedicationId(null, medication.getId()));
            item.setMedication(medication);
            item.setDosage(itemReq.dosage().trim());
            item.setPackageCount(itemReq.packageCount());
            item.setInstructions(itemReq.instructions() != null ? itemReq.instructions().trim() : null);

            prescription.addItem(item);
        }

        Prescription saved = prescriptionRepository.save(prescription);
        return PrescriptionDto.fromEntity(saved);
    }

    @Transactional(readOnly = true) public List<PrescriptionDto> getRecent() { return prescriptionRepository.findTop50ByOrderByIssuedAtDesc().stream().map(PrescriptionDto::fromEntity).toList(); }

    @Transactional(readOnly = true)
    public Page<MedicationDto> searchMedications(String query, boolean inStockOnly, Pageable pageable) {
        String clean = query == null ? "" : query.trim();
        return medicationRepository.searchWithStock(clean, inStockOnly, pageable)
                .map(MedicationDto::fromEntity);
    }

    @Transactional
    public MedicationDto updateStock(Long medicationId, int delta) {
        Medication med = medicationRepository.findById(medicationId)
                .orElseThrow(() -> new EntityNotFoundException("Liek nebol nájdený."));
        int current = med.getStockQuantity() != null ? med.getStockQuantity() : 0;
        int updated = current + delta;
        if (updated < 0) {
            throw new IllegalArgumentException("Na sklade nie je dostatok balení (aktuálne: " + current + " ks).");
        }
        med.setStockQuantity(updated);
        return MedicationDto.fromEntity(medicationRepository.save(med));
    }

    @Transactional
    public PrescriptionDto dispensePrescription(Long prescriptionId) {
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new EntityNotFoundException("Recept nebol nájdený."));

        if (!"ACTIVE".equals(prescription.getStatus())) {
            throw new IllegalStateException("Tento recept už bol vydaný alebo zrušený.");
        }
        if (prescription.getValidUntil().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Platnosť receptu už vypršala (" + prescription.getValidUntil() + ").");
        }

        for (PrescriptionMedication item : prescription.getItems()) {
            Medication med = item.getMedication();
            int stock = med.getStockQuantity() != null ? med.getStockQuantity() : 0;
            if (stock < item.getPackageCount()) {
                throw new IllegalStateException(
                        "Nedostatok na sklade pre liek " + med.getName() +
                                " (požadované: " + item.getPackageCount() + " ks, na sklade: " + stock + " ks)."
                );
            }
            med.setStockQuantity(stock - item.getPackageCount());
            medicationRepository.save(med);
        }

        prescription.setStatus("DISPENSED");
        prescription.setDispensedAt(Instant.now());
        return PrescriptionDto.fromEntity(prescriptionRepository.save(prescription));
    }

    @Transactional(readOnly = true)
    public List<PrescriptionDto> getMyPrescriptions(String username) {
        return prescriptionRepository.findByPatientUsername(username)
                .stream()
                .map(PrescriptionDto::fromEntity)
                .toList();
    }
}

