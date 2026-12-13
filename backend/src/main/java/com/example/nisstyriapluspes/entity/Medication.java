package com.example.nisstyriapluspes.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "medication")
public class Medication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sukl_code", nullable = false, unique = true, length = 16)
    private String suklCode;

    @Column(name = "name", nullable = false, length = 512)
    private String name;

    @Column(name = "supplement", length = 512)
    private String supplement;

    @Column(name = "atc_code", length = 16)
    private String atcCode;

    @Column(name = "atc_name_sk", length = 512)
    private String atcNameSk;

    @Column(name = "indication_group", length = 32)
    private String indicationGroup;

    @Column(name = "dispensing_mode", length = 16)
    private String dispensingMode;

    @Column(name = "strength", length = 255)
    private String strength;

    @Column(name = "package_quantity")
    private Integer packageQuantity;

    @Column(name = "form_code", length = 32)
    private String formCode;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity = 0;

    public Medication() {}

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getSuklCode() { return suklCode; }
    public void setSuklCode(String suklCode) { this.suklCode = suklCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSupplement() { return supplement; }
    public void setSupplement(String supplement) { this.supplement = supplement; }

    public String getAtcCode() { return atcCode; }
    public void setAtcCode(String atcCode) { this.atcCode = atcCode; }

    public String getAtcNameSk() { return atcNameSk; }
    public void setAtcNameSk(String atcNameSk) { this.atcNameSk = atcNameSk; }

    public String getIndicationGroup() { return indicationGroup; }
    public void setIndicationGroup(String indicationGroup) { this.indicationGroup = indicationGroup; }

    public String getDispensingMode() { return dispensingMode; }
    public void setDispensingMode(String dispensingMode) { this.dispensingMode = dispensingMode; }

    public String getStrength() { return strength; }
    public void setStrength(String strength) { this.strength = strength; }

    public Integer getPackageQuantity() { return packageQuantity; }
    public void setPackageQuantity(Integer packageQuantity) { this.packageQuantity = packageQuantity; }

    public String getFormCode() { return formCode; }
    public void setFormCode(String formCode) { this.formCode = formCode; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
}
