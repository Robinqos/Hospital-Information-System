package com.example.nisstyriapluspes.entity;

import com.example.nisstyriapluspes.enums.ExaminationStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "examination")
public class Examination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_record_id", nullable = false)
    private PatientRecord patientRecord;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Employee doctor;

    @Column(name = "examined_at", nullable = false)
    private Instant examinedAt;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "finding", columnDefinition = "TEXT")
    private String finding;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExaminationStatus status = ExaminationStatus.OPEN;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "examination_diagnosis",
            joinColumns = @JoinColumn(name = "examination_id"),
            inverseJoinColumns = @JoinColumn(name = "diagnosis_id")
    )
    @OrderBy("code ASC")
    @BatchSize(size = 50)
    private Set<Diagnosis> diagnoses = new LinkedHashSet<>();

    public Examination() {
    }

    @PrePersist
    protected void onCreate() {
        if (examinedAt == null) {
            examinedAt = Instant.now();
        }
        if (status == null) {
            status = ExaminationStatus.OPEN;
        }
    }

    public Long getId() {
        return id;
    }

    public PatientRecord getPatientRecord() {
        return patientRecord;
    }

    public void setPatientRecord(PatientRecord patientRecord) {
        this.patientRecord = patientRecord;
    }

    public Employee getDoctor() {
        return doctor;
    }

    public void setDoctor(Employee doctor) {
        this.doctor = doctor;
    }

    public Instant getExaminedAt() {
        return examinedAt;
    }

    public void setExaminedAt(Instant examinedAt) {
        this.examinedAt = examinedAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFinding() {
        return finding;
    }

    public void setFinding(String finding) {
        this.finding = finding;
    }

    public ExaminationStatus getStatus() {
        return status;
    }

    public void setStatus(ExaminationStatus status) {
        this.status = status;
    }

    public Set<Diagnosis> getDiagnoses() {
        return diagnoses;
    }

    public void setDiagnoses(Set<Diagnosis> diagnoses) {
        this.diagnoses = diagnoses;
    }
}
