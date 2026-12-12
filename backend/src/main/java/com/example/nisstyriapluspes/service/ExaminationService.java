package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;
import com.example.nisstyriapluspes.dto.examination.CreateExaminationRequest;
import com.example.nisstyriapluspes.dto.examination.ExaminationResponse;
import com.example.nisstyriapluspes.dto.examination.UpdateExaminationRequest;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.entity.Employee;
import com.example.nisstyriapluspes.entity.Examination;
import com.example.nisstyriapluspes.entity.Patient;
import com.example.nisstyriapluspes.entity.PatientRecord;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.enums.ExaminationStatus;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.ExaminationRepository;
import com.example.nisstyriapluspes.repository.PatientRecordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final PatientRecordRepository patientRecordRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final EmployeeRepository employeeRepository;
    private final AppUserRepository appUserRepository;
    private final DiagnosisService diagnosisService;
    private final AuditService auditService;

    public ExaminationService(
            ExaminationRepository examinationRepository,
            PatientRecordRepository patientRecordRepository,
            DiagnosisRepository diagnosisRepository,
            EmployeeRepository employeeRepository,
            AppUserRepository appUserRepository,
            DiagnosisService diagnosisService,
            AuditService auditService
    ) {
        this.examinationRepository = examinationRepository;
        this.patientRecordRepository = patientRecordRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.employeeRepository = employeeRepository;
        this.appUserRepository = appUserRepository;
        this.diagnosisService = diagnosisService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<ExaminationResponse> getExaminations(
            String search,
            ExaminationStatus status,
            int page,
            int size,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Order.desc("examinedAt"))
        );

        String searchValue = search == null ? "" : search.trim();
        boolean filterByStatus = status != null;
        ExaminationStatus effectiveStatus =
                status != null ? status : ExaminationStatus.OPEN;

        Page<ExaminationResponse> result = examinationRepository
                .searchExaminations(
                        searchValue,
                        filterByStatus,
                        effectiveStatus,
                        pageable
                )
                .map(this::toResponse);

        auditService.log(
                actor,
                null,
                AuditAction.EXAMINATION_VIEW,
                "Viewed examination list",
                "examination",
                null,
                true
        );

        return result;
    }

    @Transactional(readOnly = true)
    public List<ExaminationResponse> getPatientExaminations(
            Long patientId,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);
        PatientRecord record = findRecordByPatientId(patientId);

        List<ExaminationResponse> examinations = examinationRepository
                .findByPatientRecordIdOrderByExaminedAtDesc(record.getId())
                .stream()
                .map(this::toResponse)
                .toList();

        auditService.log(
                actor,
                null,
                AuditAction.EXAMINATION_VIEW,
                "Viewed patient examination history",
                "patient_record",
                record.getId(),
                true
        );

        return examinations;
    }

    @Transactional(readOnly = true)
    public ExaminationResponse getExamination(
            Long examinationId,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);

        Examination examination = examinationRepository
                .findDetailedById(examinationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination not found"
                ));

        auditService.log(
                actor,
                null,
                AuditAction.EXAMINATION_VIEW,
                "Viewed examination detail",
                "examination",
                examination.getId(),
                true
        );

        return toResponse(examination);
    }

    @Transactional
    public ExaminationResponse createExamination(
            Long patientId,
            CreateExaminationRequest request,
            String doctorUsername
    ) {
        AppUser actor = requireDoctorActor(doctorUsername);
        Employee doctor = resolveOrCreateDoctorEmployee(actor);
        PatientRecord record = findRecordByPatientId(patientId);

        String description = normalizeOptional(request.description());
        String finding = normalizeOptional(request.finding());
        validateClinicalNotes(description, finding);

        Set<Diagnosis> diagnoses = resolveSelectableDiagnoses(
                request.diagnosisIds()
        );

        Examination examination = new Examination();
        examination.setPatientRecord(record);
        examination.setDoctor(doctor);
        examination.setExaminedAt(Instant.now());
        examination.setDescription(description);
        examination.setFinding(finding);
        examination.setStatus(
                request.status() != null
                        ? request.status()
                        : ExaminationStatus.OPEN
        );
        examination.setDiagnoses(diagnoses);

        examination = examinationRepository.save(examination);

        auditService.logInTransaction(
                actor,
                null,
                AuditAction.EXAMINATION_CREATE,
                "Created examination record",
                "examination",
                examination.getId(),
                true
        );

        return toResponse(examination);
    }

    @Transactional
    public ExaminationResponse updateExamination(
            Long examinationId,
            UpdateExaminationRequest request,
            String doctorUsername
    ) {
        AppUser actor = requireDoctorActor(doctorUsername);

        Examination examination = examinationRepository
                .findDetailedById(examinationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination not found"
                ));

        if (examination.getStatus() == ExaminationStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Closed examination cannot be modified"
            );
        }

        String description = normalizeOptional(request.description());
        String finding = normalizeOptional(request.finding());
        validateClinicalNotes(description, finding);

        Set<Diagnosis> diagnoses = resolveSelectableDiagnoses(
                request.diagnosisIds()
        );

        examination.setDescription(description);
        examination.setFinding(finding);
        examination.setStatus(request.status());
        examination.setDiagnoses(diagnoses);

        examination = examinationRepository.save(examination);

        auditService.logInTransaction(
                actor,
                null,
                AuditAction.EXAMINATION_UPDATE,
                "Updated examination record",
                "examination",
                examination.getId(),
                true
        );

        return toResponse(examination);
    }

    private Set<Diagnosis> resolveSelectableDiagnoses(List<Long> diagnosisIds) {
        if (diagnosisIds == null || diagnosisIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one diagnosis is required"
            );
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : diagnosisIds) {
            if (id == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Diagnosis identifier must not be null"
                );
            }
            uniqueIds.add(id);
        }

        Map<Long, Diagnosis> foundById = diagnosisRepository
                .findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Diagnosis::getId, Function.identity()));

        Set<Diagnosis> validated = new LinkedHashSet<>();
        for (Long id : uniqueIds) {
            Diagnosis diagnosis = foundById.get(id);
            if (diagnosis == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Diagnosis not found: " + id
                );
            }
            if (!diagnosis.isSelectable()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Diagnosis code " + diagnosis.getCode()
                                + " is a group or category header and cannot be assigned"
                );
            }
            validated.add(diagnosis);
        }

        return validated;
    }

    private void validateClinicalNotes(String description, String finding) {
        if (description == null && finding == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Either examination description or finding must be provided"
            );
        }
    }

    private Employee resolveOrCreateDoctorEmployee(AppUser doctorUser) {
        Person person = doctorUser.getPerson();
        return employeeRepository
                .findByPersonId(person.getId())
                .orElseGet(() -> {
                    Employee employee = new Employee();
                    employee.setPerson(person);
                    employee.setPosition("Lekár");
                    return employeeRepository.save(employee);
                });
    }

    private PatientRecord findRecordByPatientId(Long patientId) {
        return patientRecordRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient record not found"
                ));
    }

    private AppUser requireDoctorActor(String username) {
        AppUser actor = findActor(username);
        if (!"DOCTOR".equals(actor.getRole().getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only doctors can create or modify examinations"
            );
        }
        return actor;
    }

    private AppUser findActor(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ExaminationResponse toResponse(Examination examination) {
        PatientRecord record = examination.getPatientRecord();
        Patient patient = record.getPatient();
        Person patientPerson = patient.getPerson();
        Employee doctor = examination.getDoctor();
        Person doctorPerson = doctor.getPerson();

        List<DiagnosisResponse> diagnoses = examination.getDiagnoses()
                .stream()
                .sorted(Comparator.comparing(Diagnosis::getCode))
                .map(diagnosisService::toResponse)
                .toList();

        return new ExaminationResponse(
                examination.getId(),
                patient.getId(),
                record.getId(),
                record.getRecordNumber(),
                patientPerson.getFirstName(),
                patientPerson.getLastName(),
                patientPerson.getPersonalNumber(),
                doctor.getId(),
                doctorPerson.getFirstName() + " " + doctorPerson.getLastName(),
                doctor.getClinic() != null ? doctor.getClinic().getName() : null,
                examination.getExaminedAt(),
                examination.getDescription(),
                examination.getFinding(),
                examination.getStatus().name(),
                diagnoses
        );
    }
}
