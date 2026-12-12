package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.PatientRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRecordRepository extends JpaRepository<PatientRecord, Long> {

    @EntityGraph(attributePaths = {
            "patient",
            "patient.person",
            "patient.primaryDoctor",
            "patient.primaryDoctor.person"
    })
    Optional<PatientRecord> findByPatientId(Long patientId);

    boolean existsByRecordNumber(String recordNumber);

    @EntityGraph(attributePaths = {
            "patient",
            "patient.person",
            "patient.primaryDoctor",
            "patient.primaryDoctor.person"
    })
    @Query("""
            SELECT pr FROM PatientRecord pr
            JOIN pr.patient pt
            JOIN pt.person p
            WHERE (
                :search = ''
                OR LOWER(pr.recordNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(CONCAT(p.firstName, ' ', p.lastName))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR (
                    p.personalNumber IS NOT NULL
                    AND LOWER(p.personalNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                )
            )
            """)
    Page<PatientRecord> searchPatientRecords(
            @Param("search") String search,
            Pageable pageable
    );
}
