package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Prescription;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    @EntityGraph(attributePaths = {"items", "items.medication"})
    List<Prescription> findByExaminationIdOrderByIssuedAtDesc(Long examinationId);

    @EntityGraph(attributePaths = {"items", "items.medication"})
    List<Prescription> findByExaminationPatientRecordIdOrderByIssuedAtDesc(Long patientRecordId);

    @EntityGraph(attributePaths = {"items", "items.medication", "examination", "examination.patientRecord", "examination.patientRecord.patient", "examination.patientRecord.patient.person"})
    List<Prescription> findTop50ByOrderByIssuedAtDesc();

    @EntityGraph(attributePaths = {"items", "items.medication"})
    @Query("""
    SELECT p FROM Prescription p
    JOIN p.examination e
    JOIN e.patientRecord pr
    JOIN pr.patient pat
    JOIN AppUser u ON u.person = pat.person
    WHERE u.username = :username
    ORDER BY p.issuedAt DESC
""")
    List<Prescription> findByPatientUsername(@Param("username") String username);

}

