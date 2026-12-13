package com.example.nisstyriapluspes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "atc_group")
public class AtcGroup {

    @Id
    @Column(name = "code", length = 16)
    private String code;

    @Column(name = "parent_code", length = 16)
    private String parentCode;

    @Column(name = "level", nullable = false)
    private Short level;

    @Column(name = "name_en", nullable = false, length = 512)
    private String nameEn;

    @Column(name = "name_sk", nullable = false, length = 512)
    private String nameSk;

    @Column(name = "external_id")
    private Integer externalId;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public AtcGroup() {}

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getParentCode() { return parentCode; }
    public void setParentCode(String parentCode) { this.parentCode = parentCode; }

    public Short getLevel() { return level; }
    public void setLevel(Short level) { this.level = level; }

    public String getNameEn() { return nameEn; }
    public void setNameEn(String nameEn) { this.nameEn = nameEn; }

    public String getNameSk() { return nameSk; }
    public void setNameSk(String nameSk) { this.nameSk = nameSk; }

    public Integer getExternalId() { return externalId; }
    public void setExternalId(Integer externalId) { this.externalId = externalId; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
