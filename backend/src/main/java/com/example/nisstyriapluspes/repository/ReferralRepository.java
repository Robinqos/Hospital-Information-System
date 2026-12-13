package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Referral;
import com.example.nisstyriapluspes.enums.ReferralStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReferralRepository extends JpaRepository<Referral, Long> {

    boolean existsByExaminationIdAndReason(Long examinationId, String reason);

    @EntityGraph(attributePaths = {
            "examination", "patient", "patient.person", "requestingDoctor",
            "requestingDoctor.person", "examinationType", "targetClinic", "diagnoses"
    })
    Optional<Referral> findDetailedById(Long id);

    @EntityGraph(attributePaths = {
            "examination", "patient", "patient.person", "requestingDoctor",
            "requestingDoctor.person", "examinationType", "targetClinic", "diagnoses"
    })
    @Query("""
            SELECT r FROM Referral r
            JOIN r.patient p
            JOIN p.person pp
            JOIN r.requestingDoctor d
            JOIN d.person dp
            WHERE (:filterByStatus = false OR r.status = :status)
              AND (
                  :search = ''
                  OR LOWER(pp.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(pp.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(CONCAT(pp.firstName, ' ', pp.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(r.examinationType.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(r.examinationType.code) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
    Page<Referral> search(
            @Param("search") String search,
            @Param("filterByStatus") boolean filterByStatus,
            @Param("status") ReferralStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "examination", "patient", "patient.person", "requestingDoctor",
            "requestingDoctor.person", "examinationType", "targetClinic", "diagnoses"
    })
    @Query("""
            SELECT r FROM Referral r
            WHERE r.requestingDoctor.person.id = :doctorPersonId
              AND (:filterByStatus = false OR r.status = :status)
              AND (
                  :search = ''
                  OR LOWER(r.patient.person.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(r.patient.person.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(CONCAT(r.patient.person.firstName, ' ', r.patient.person.lastName))
                      LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(r.examinationType.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(r.examinationType.code) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
    Page<Referral> searchForDoctor(
            @Param("doctorPersonId") Long doctorPersonId,
            @Param("search") String search,
            @Param("filterByStatus") boolean filterByStatus,
            @Param("status") ReferralStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "examination", "examinationType", "targetClinic", "requestingDoctor",
            "requestingDoctor.person", "diagnoses"
    })
    @Query("SELECT r FROM Referral r WHERE r.patient.person.id = :patientPersonId")
    Page<Referral> findForPatient(
            @Param("patientPersonId") Long patientPersonId,
            Pageable pageable
    );
}
