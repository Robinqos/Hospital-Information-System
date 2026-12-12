package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.enums.DiagnosisNodeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {

    Optional<Diagnosis> findByCodeIgnoreCase(String code);

    List<Diagnosis> findByNodeTypeOrderByCodeAsc(DiagnosisNodeType nodeType);

    List<Diagnosis> findByParentCodeOrderByCodeAsc(String parentCode);

    @Query(
            value = """
                    SELECT d FROM Diagnosis d
                    WHERE (:filterByChapter = false OR d.chapterCode = :chapterCode)
                      AND (:selectableOnly = false OR d.selectable = true)
                      AND (
                          :hasQuery = false
                          OR LOWER(d.code) LIKE :containsPattern
                          OR LOWER(d.name) LIKE :containsPattern
                      )
                    ORDER BY
                      CASE
                        WHEN :hasQuery = true AND LOWER(d.code) = :exactQuery THEN 0
                        WHEN :hasQuery = true AND LOWER(d.code) LIKE :prefixPattern THEN 1
                        ELSE 2
                      END,
                      d.code ASC
                    """,
            countQuery = """
                    SELECT COUNT(d) FROM Diagnosis d
                    WHERE (:filterByChapter = false OR d.chapterCode = :chapterCode)
                      AND (:selectableOnly = false OR d.selectable = true)
                      AND (
                          :hasQuery = false
                          OR LOWER(d.code) LIKE :containsPattern
                          OR LOWER(d.name) LIKE :containsPattern
                      )
                    """
    )
    Page<Diagnosis> search(
            @Param("hasQuery") boolean hasQuery,
            @Param("exactQuery") String exactQuery,
            @Param("prefixPattern") String prefixPattern,
            @Param("containsPattern") String containsPattern,
            @Param("filterByChapter") boolean filterByChapter,
            @Param("chapterCode") String chapterCode,
            @Param("selectableOnly") boolean selectableOnly,
            Pageable pageable
    );
}
