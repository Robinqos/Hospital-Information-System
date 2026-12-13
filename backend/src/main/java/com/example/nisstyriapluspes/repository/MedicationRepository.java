package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Medication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface MedicationRepository extends JpaRepository<Medication, Long> {

    Optional<Medication> findBySuklCode(String suklCode);

    @Query("""
        SELECT m FROM Medication m
        WHERE m.active = true AND (
            LOWER(m.name) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(m.atcNameSk) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(m.suklCode) = LOWER(:q)
            OR LOWER(m.atcCode) LIKE LOWER(CONCAT(:q, '%'))
        )
        ORDER BY m.name ASC, m.supplement ASC
    """)
    Page<Medication> searchActive(@Param("q") String query, Pageable pageable);

    @Query("""
    SELECT m FROM Medication m
    WHERE m.active = true
      AND (:inStockOnly = false OR m.stockQuantity > 0)
      AND (
        :q = ''
        OR LOWER(m.name) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(m.atcNameSk) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(m.suklCode) = LOWER(:q)
        OR LOWER(m.atcCode) LIKE LOWER(CONCAT(:q, '%'))
      )
    ORDER BY m.stockQuantity DESC, m.name ASC, m.supplement ASC
""")
    Page<Medication> searchWithStock(
            @Param("q") String query,
            @Param("inStockOnly") boolean inStockOnly,
            Pageable pageable
    );
}
