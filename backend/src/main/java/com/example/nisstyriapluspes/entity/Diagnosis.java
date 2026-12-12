package com.example.nisstyriapluspes.entity;

import com.example.nisstyriapluspes.enums.DiagnosisNodeType;
import jakarta.persistence.*;

@Entity
@Table(name = "diagnosis")
public class Diagnosis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "chapter_code", nullable = false, length = 20)
    private String chapterCode;

    @Column(name = "chapter_name", nullable = false, length = 200)
    private String chapterName;

    @Column(name = "parent_code", length = 20)
    private String parentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "node_type", nullable = false, length = 20)
    private DiagnosisNodeType nodeType;

    @Column(name = "selectable", nullable = false)
    private boolean selectable;

    public Diagnosis() {
    }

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

    public String getChapterCode() {
        return chapterCode;
    }

    public void setChapterCode(String chapterCode) {
        this.chapterCode = chapterCode;
    }

    public String getChapterName() {
        return chapterName;
    }

    public void setChapterName(String chapterName) {
        this.chapterName = chapterName;
    }

    public String getParentCode() {
        return parentCode;
    }

    public void setParentCode(String parentCode) {
        this.parentCode = parentCode;
    }

    public DiagnosisNodeType getNodeType() {
        return nodeType;
    }

    public void setNodeType(DiagnosisNodeType nodeType) {
        this.nodeType = nodeType;
    }

    public boolean isSelectable() {
        return selectable;
    }

    public void setSelectable(boolean selectable) {
        this.selectable = selectable;
    }
}
