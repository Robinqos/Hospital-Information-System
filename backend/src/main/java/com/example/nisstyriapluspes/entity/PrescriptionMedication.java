package com.example.nisstyriapluspes.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "prescription_medication")
public class PrescriptionMedication {

    @EmbeddedId
    private PrescriptionMedicationId id = new PrescriptionMedicationId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("prescriptionId")
    @JoinColumn(name = "prescription_id")
    private Prescription prescription;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("medicationId")
    @JoinColumn(name = "medication_id")
    private Medication medication;

    @Column(name = "dosage", nullable = false, columnDefinition = "TEXT")
    private String dosage;

    @Column(name = "package_count", nullable = false)
    private Integer packageCount = 1;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    public PrescriptionMedication() {}

    public PrescriptionMedicationId getId() { return id; }
    public void setId(PrescriptionMedicationId id) { this.id = id; }

    public Prescription getPrescription() { return prescription; }
    public void setPrescription(Prescription prescription) { this.prescription = prescription; }

    public Medication getMedication() { return medication; }
    public void setMedication(Medication medication) { this.medication = medication; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public Integer getPackageCount() { return packageCount; }
    public void setPackageCount(Integer packageCount) { this.packageCount = packageCount; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
}

