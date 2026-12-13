package com.example.nisstyriapluspes.entity;

import com.example.nisstyriapluspes.enums.ReferralExaminationCategory;
import jakarta.persistence.*;

@Entity
@Table(name = "examination_type")
public class ExaminationType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferralExaminationCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_clinic_id")
    private Clinic defaultClinic;

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ReferralExaminationCategory getCategory() {
        return category;
    }

    public void setCategory(ReferralExaminationCategory category) {
        this.category = category;
    }

    public Clinic getDefaultClinic() {
        return defaultClinic;
    }

    public void setDefaultClinic(Clinic defaultClinic) {
        this.defaultClinic = defaultClinic;
    }
}
