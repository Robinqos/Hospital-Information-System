package com.example.nisstyriapluspes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class PrescriptionMedicationId implements Serializable {

    @Column(name = "prescription_id")
    private Long prescriptionId;

    @Column(name = "medication_id")
    private Long medicationId;

    public PrescriptionMedicationId() {}

    public PrescriptionMedicationId(Long prescriptionId, Long medicationId) {
        this.prescriptionId = prescriptionId;
        this.medicationId = medicationId;
    }

    public Long getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(Long prescriptionId) { this.prescriptionId = prescriptionId; }

    public Long getMedicationId() { return medicationId; }
    public void setMedicationId(Long medicationId) { this.medicationId = medicationId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PrescriptionMedicationId that)) return false;
        return Objects.equals(prescriptionId, that.prescriptionId) && Objects.equals(medicationId, that.medicationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(prescriptionId, medicationId);
    }
}
