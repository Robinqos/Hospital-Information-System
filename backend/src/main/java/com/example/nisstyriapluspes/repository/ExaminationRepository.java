package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Examination;
import com.example.nisstyriapluspes.enums.ExaminationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    Optional<Examination> findFirstByPatientRecordIdOrderByExaminedAtDesc(Long patientRecordId);

    @EntityGraph(attributePaths = {
            "patientRecord",
            "patientRecord.patient",
            "patientRecord.patient.person",
            "doctor",
            "doctor.person",
            "doctor.clinic",
            "diagnoses"
    })
    List<Examination> findByPatientRecordIdOrderByExaminedAtDesc(Long patientRecordId);

    @EntityGraph(attributePaths = {
            "patientRecord",
            "patientRecord.patient",
            "patientRecord.patient.person",
            "doctor",
            "doctor.person",
            "doctor.clinic",
            "diagnoses"
    })
    @Query("SELECT e FROM Examination e WHERE e.id = :id")
    Optional<Examination> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "patientRecord",
            "patientRecord.patient",
            "patientRecord.patient.person",
            "doctor",
            "doctor.person",
            "doctor.clinic"
    })
    @Query("""
            SELECT e FROM Examination e
            JOIN e.patientRecord pr
            JOIN pr.patient pt
            JOIN pt.person pp
            JOIN e.doctor doc
            JOIN doc.person dp
            WHERE (:filterByStatus = false OR e.status = :status)
              AND (
                  :search = ''
                  OR LOWER(pr.recordNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(pp.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(pp.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(CONCAT(pp.firstName, ' ', pp.lastName))
                      LIKE LOWER(CONCAT('%', :search, '%'))
                  OR (
                      pp.personalNumber IS NOT NULL
                      AND LOWER(pp.personalNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
                  OR LOWER(CONCAT(dp.firstName, ' ', dp.lastName))
                      LIKE LOWER(CONCAT('%', :search, '%'))
                  OR EXISTS (
                      SELECT 1 FROM e.diagnoses d
                      WHERE LOWER(d.code) LIKE LOWER(CONCAT('%', :search, '%'))
                         OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
              )
            """)
    Page<Examination> searchExaminations(
            @Param("search") String search,
            @Param("filterByStatus") boolean filterByStatus,
            @Param("status") ExaminationStatus status,
            Pageable pageable
    );
}
