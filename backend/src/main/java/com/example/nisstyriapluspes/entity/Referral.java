package com.example.nisstyriapluspes.entity;

import com.example.nisstyriapluspes.enums.ReferralStatus;
import com.example.nisstyriapluspes.enums.ReferralUrgency;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "referral")
public class Referral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_id", nullable = false)
    private Examination examination;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requesting_doctor_id", nullable = false)
    private Employee requestingDoctor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_type_id", nullable = false)
    private ExaminationType examinationType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_clinic_id", nullable = false)
    private Clinic targetClinic;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "clinical_information", columnDefinition = "TEXT")
    private String clinicalInformation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferralUrgency urgency;

    @Column(name = "preferred_date")
    private LocalDate preferredDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferralStatus status = ReferralStatus.CREATED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "referral_diagnosis",
            joinColumns = @JoinColumn(name = "referral_id"),
            inverseJoinColumns = @JoinColumn(name = "diagnosis_id")
    )
    @OrderBy("code ASC")
    @BatchSize(size = 50)
    private Set<Diagnosis> diagnoses = new LinkedHashSet<>();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = ReferralStatus.CREATED;
        }
    }

    public Long getId() { return id; }
    public Examination getExamination() { return examination; }
    public void setExamination(Examination examination) { this.examination = examination; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public Employee getRequestingDoctor() { return requestingDoctor; }
    public void setRequestingDoctor(Employee requestingDoctor) { this.requestingDoctor = requestingDoctor; }
    public ExaminationType getExaminationType() { return examinationType; }
    public void setExaminationType(ExaminationType examinationType) { this.examinationType = examinationType; }
    public Clinic getTargetClinic() { return targetClinic; }
    public void setTargetClinic(Clinic targetClinic) { this.targetClinic = targetClinic; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getClinicalInformation() { return clinicalInformation; }
    public void setClinicalInformation(String clinicalInformation) { this.clinicalInformation = clinicalInformation; }
    public ReferralUrgency getUrgency() { return urgency; }
    public void setUrgency(ReferralUrgency urgency) { this.urgency = urgency; }
    public LocalDate getPreferredDate() { return preferredDate; }
    public void setPreferredDate(LocalDate preferredDate) { this.preferredDate = preferredDate; }
    public ReferralStatus getStatus() { return status; }
    public void setStatus(ReferralStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Set<Diagnosis> getDiagnoses() { return diagnoses; }
    public void setDiagnoses(Set<Diagnosis> diagnoses) { this.diagnoses = diagnoses; }
}
