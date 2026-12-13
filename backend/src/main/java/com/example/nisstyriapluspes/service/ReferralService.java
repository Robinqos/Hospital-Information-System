package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.diagnosis.DiagnosisResponse;
import com.example.nisstyriapluspes.dto.referral.CreateReferralRequest;
import com.example.nisstyriapluspes.dto.referral.ExaminationTypeResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralClinicResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralPatientResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralResponse;
import com.example.nisstyriapluspes.dto.referral.UpdateReferralStatusRequest;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Clinic;
import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.entity.Employee;
import com.example.nisstyriapluspes.entity.Examination;
import com.example.nisstyriapluspes.entity.ExaminationType;
import com.example.nisstyriapluspes.entity.Referral;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.enums.ReferralStatus;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.ClinicRepository;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.ExaminationRepository;
import com.example.nisstyriapluspes.repository.ExaminationTypeRepository;
import com.example.nisstyriapluspes.repository.ReferralRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReferralService {

    private final ReferralRepository referralRepository;
    private final ExaminationTypeRepository examinationTypeRepository;
    private final ExaminationRepository examinationRepository;
    private final EmployeeRepository employeeRepository;
    private final AppUserRepository appUserRepository;
    private final ClinicRepository clinicRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final DiagnosisService diagnosisService;
    private final AuditService auditService;

    public ReferralService(
            ReferralRepository referralRepository,
            ExaminationTypeRepository examinationTypeRepository,
            ExaminationRepository examinationRepository,
            EmployeeRepository employeeRepository,
            AppUserRepository appUserRepository,
            ClinicRepository clinicRepository,
            DiagnosisRepository diagnosisRepository,
            DiagnosisService diagnosisService,
            AuditService auditService
    ) {
        this.referralRepository = referralRepository;
        this.examinationTypeRepository = examinationTypeRepository;
        this.examinationRepository = examinationRepository;
        this.employeeRepository = employeeRepository;
        this.appUserRepository = appUserRepository;
        this.clinicRepository = clinicRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.diagnosisService = diagnosisService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ExaminationTypeResponse> getExaminationTypes() {
        return examinationTypeRepository.findAllByOrderByCategoryAscNameAsc()
                .stream()
                .map(this::toTypeResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReferralClinicResponse> getClinics() {
        return clinicRepository.findAll().stream()
                .sorted(Comparator.comparing(Clinic::getName))
                .map(clinic -> new ReferralClinicResponse(
                        clinic.getId(),
                        clinic.getName(),
                        clinic.getSpecialty(),
                        clinic.getAddress()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<ReferralResponse> getReferrals(
            String search,
            ReferralStatus status,
            int page,
            int size,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);
        String role = actor.getRole().getName();
        if (!"DOCTOR".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only doctors can view the staff referral list");
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );
        String searchValue = search == null ? "" : search.trim();

        Page<ReferralResponse> result = referralRepository.searchForDoctor(
                        actor.getPerson().getId(),
                        searchValue,
                        status != null,
                        status,
                        pageable
                )
                .map(this::toResponse);

        auditService.log(actor, null, AuditAction.REFERRAL_VIEW,
                "Viewed referral list", "referral", null, true);
        return result;
    }

    @Transactional(readOnly = true)
    public ReferralResponse getReferral(Long referralId, String actorUsername) {
        AppUser actor = findActor(actorUsername);
        Referral referral = findDetailed(referralId);
        authorizeDetail(actor, referral);

        auditService.log(actor, null, AuditAction.REFERRAL_VIEW,
                "Viewed referral detail", "referral", referralId, true);
        if ("PATIENT".equals(actor.getRole().getName())) {
            return toPatientDetailResponse(referral);
        }
        return toResponse(referral);
    }

    @Transactional(readOnly = true)
    public Page<ReferralPatientResponse> getOwnReferrals(
            int page,
            int size,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);
        if (!"PATIENT".equals(actor.getRole().getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );
        Page<ReferralPatientResponse> result = referralRepository.findForPatient(
                        actor.getPerson().getId(), pageable
                )
                .map(this::toPatientResponse);

        auditService.log(actor, null, AuditAction.REFERRAL_VIEW,
                "Viewed own referrals", "referral", null, true);
        return result;
    }

    @Transactional
    public ReferralResponse createReferral(
            CreateReferralRequest request,
            String doctorUsername
    ) {
        AppUser actor = requireDoctorActor(doctorUsername);
        Employee doctor = employeeRepository.findByPersonId(actor.getPerson().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Doctor employee profile not found"
                ));

        Examination examination = examinationRepository.findDetailedById(request.examinationId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination not found"
                ));
        if (!examination.getDoctor().getId().equals(doctor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Referral must be created from the authenticated doctor's examination"
            );
        }

        ExaminationType examinationType = examinationTypeRepository
                .findById(request.examinationTypeId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination type not found"
                ));
        Clinic targetClinic = clinicRepository.findById(request.targetClinicId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Target clinic not found"
                ));

        if (request.preferredDate() != null
                && request.preferredDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Preferred date must not be in the past"
            );
        }

        Set<Diagnosis> diagnoses = resolveSelectableDiagnoses(request.diagnosisIds());

        Referral referral = new Referral();
        referral.setExamination(examination);
        referral.setPatient(examination.getPatientRecord().getPatient());
        referral.setRequestingDoctor(doctor);
        referral.setExaminationType(examinationType);
        referral.setTargetClinic(targetClinic);
        referral.setReason(normalizeRequired(request.reason()));
        referral.setClinicalInformation(normalizeOptional(request.clinicalInformation()));
        referral.setUrgency(request.urgency());
        referral.setPreferredDate(request.preferredDate());
        referral.setStatus(ReferralStatus.CREATED);
        referral.setDiagnoses(diagnoses);

        referral = referralRepository.save(referral);

        auditService.logInTransaction(actor, null, AuditAction.REFERRAL_CREATE,
                "Created referral", "referral", referral.getId(), true);

        return toResponse(referral);
    }

    @Transactional
    public ReferralResponse updateStatus(
            Long referralId,
            UpdateReferralStatusRequest request,
            String doctorUsername
    ) {
        AppUser actor = requireDoctorActor(doctorUsername);
        Referral referral = findDetailed(referralId);

        if (!referral.getRequestingDoctor().getId()
                .equals(findDoctorEmployee(actor).getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the requesting doctor can change referral status"
            );
        }
        if (referral.getStatus() != ReferralStatus.CREATED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Referral status can no longer be changed"
            );
        }
        if (request.status() == ReferralStatus.CREATED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Created is not a status transition"
            );
        }

        referral.setStatus(request.status());
        referral = referralRepository.save(referral);

        auditService.logInTransaction(actor, null,
                AuditAction.REFERRAL_STATUS_CHANGE,
                "Changed referral status", "referral", referral.getId(), true);
        return toResponse(referral);
    }

    private Set<Diagnosis> resolveSelectableDiagnoses(List<Long> diagnosisIds) {
        if (diagnosisIds == null || diagnosisIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one diagnosis is required"
            );
        }

        Map<Long, Diagnosis> found = diagnosisRepository.findAllById(
                        new LinkedHashSet<>(diagnosisIds)
                )
                .stream()
                .collect(Collectors.toMap(Diagnosis::getId, Function.identity()));

        Set<Diagnosis> result = new LinkedHashSet<>();
        for (Long id : diagnosisIds) {
            Diagnosis diagnosis = found.get(id);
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
                                + " is not a selectable diagnosis"
                );
            }
            result.add(diagnosis);
        }
        return result;
    }

    private void authorizeDetail(AppUser actor, Referral referral) {
        String role = actor.getRole().getName();
        if ("DOCTOR".equals(role)) {
            Employee doctor = findDoctorEmployee(actor);
            if (!referral.getRequestingDoctor().getId().equals(doctor.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            return;
        }
        if ("PATIENT".equals(role)
                && referral.getPatient().getPerson().getId()
                .equals(actor.getPerson().getId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private Referral findDetailed(Long id) {
        return referralRepository.findDetailedById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Referral not found"
                ));
    }

    private AppUser requireDoctorActor(String username) {
        AppUser actor = findActor(username);
        if (!"DOCTOR".equals(actor.getRole().getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }

    private Employee findDoctorEmployee(AppUser actor) {
        return employeeRepository.findByPersonId(actor.getPerson().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Doctor employee profile not found"
                ));
    }

    private AppUser findActor(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));
    }

    private String normalizeRequired(String value) {
        String normalized = normalizeOptional(value);
        if (normalized == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reason is required"
            );
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ExaminationTypeResponse toTypeResponse(ExaminationType type) {
        Clinic clinic = type.getDefaultClinic();
        return new ExaminationTypeResponse(
                type.getId(),
                type.getCode(),
                type.getName(),
                type.getCategory().name(),
                clinic == null ? null : clinic.getId(),
                clinic == null ? null : clinic.getName()
        );
    }

    private ReferralPatientResponse toPatientResponse(Referral referral) {
        return new ReferralPatientResponse(
                referral.getId(),
                toTypeResponse(referral.getExaminationType()),
                referral.getTargetClinic().getId(),
                referral.getTargetClinic().getName(),
                referral.getUrgency().name(),
                referral.getPreferredDate(),
                referral.getStatus().name(),
                referral.getCreatedAt()
        );
    }

    private ReferralResponse toPatientDetailResponse(Referral referral) {
        return new ReferralResponse(
                referral.getId(),
                referral.getExamination().getId(),
                referral.getPatient().getId(),
                null,
                null,
                null,
                null,
                null,
                toTypeResponse(referral.getExaminationType()),
                referral.getTargetClinic().getId(),
                referral.getTargetClinic().getName(),
                null,
                null,
                referral.getUrgency().name(),
                referral.getPreferredDate(),
                referral.getStatus().name(),
                referral.getCreatedAt(),
                List.of()
        );
    }

    private ReferralResponse toResponse(Referral referral) {
        var patientPerson = referral.getPatient().getPerson();
        var doctorPerson = referral.getRequestingDoctor().getPerson();
        var examination = referral.getExamination();
        var record = examination.getPatientRecord();

        List<DiagnosisResponse> diagnoses = referral.getDiagnoses().stream()
                .sorted(Comparator.comparing(Diagnosis::getCode))
                .map(diagnosisService::toResponse)
                .toList();

        return new ReferralResponse(
                referral.getId(),
                examination.getId(),
                referral.getPatient().getId(),
                patientPerson.getFirstName(),
                patientPerson.getLastName(),
                record.getRecordNumber(),
                referral.getRequestingDoctor().getId(),
                doctorPerson.getFirstName() + " " + doctorPerson.getLastName(),
                toTypeResponse(referral.getExaminationType()),
                referral.getTargetClinic().getId(),
                referral.getTargetClinic().getName(),
                referral.getReason(),
                referral.getClinicalInformation(),
                referral.getUrgency().name(),
                referral.getPreferredDate(),
                referral.getStatus().name(),
                referral.getCreatedAt(),
                diagnoses
        );
    }
}
