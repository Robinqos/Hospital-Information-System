package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.patient.CreatePatientRequest;
import com.example.nisstyriapluspes.dto.patient.DoctorOptionResponse;
import com.example.nisstyriapluspes.dto.patient.PatientDetailResponse;
import com.example.nisstyriapluspes.dto.patient.PatientSummaryResponse;
import com.example.nisstyriapluspes.dto.patient.UpdatePatientRequest;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Employee;
import com.example.nisstyriapluspes.entity.Patient;
import com.example.nisstyriapluspes.entity.PatientRecord;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.PatientRecordRepository;
import com.example.nisstyriapluspes.repository.PatientRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientRecordRepository patientRecordRepository;
    private final PersonRepository personRepository;
    private final EmployeeRepository employeeRepository;
    private final AppUserRepository appUserRepository;
    private final AuditService auditService;

    public PatientService(
            PatientRepository patientRepository,
            PatientRecordRepository patientRecordRepository,
            PersonRepository personRepository,
            EmployeeRepository employeeRepository,
            AppUserRepository appUserRepository,
            AuditService auditService
    ) {
        this.patientRepository = patientRepository;
        this.patientRecordRepository = patientRecordRepository;
        this.personRepository = personRepository;
        this.employeeRepository = employeeRepository;
        this.appUserRepository = appUserRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<PatientSummaryResponse> getPatients(
            String search,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.asc("patient.person.lastName"),
                        Sort.Order.asc("patient.person.firstName")
                )
        );

        String searchValue = search == null ? "" : search.trim();

        return patientRecordRepository
                .searchPatientRecords(searchValue, pageable)
                .map(this::toSummaryResponse);
    }

    @Transactional(readOnly = true)
    public PatientDetailResponse getPatient(Long patientId, String actorUsername) {
        AppUser actor = findActor(actorUsername);
        PatientRecord record = findRecordByPatientId(patientId);

        auditService.log(
                actor,
                null,
                AuditAction.PATIENT_RECORD_VIEW,
                "Viewed patient medical record",
                "patient_record",
                record.getId(),
                true
        );

        return toDetailResponse(record);
    }

    @Transactional
    public PatientDetailResponse createPatient(
            CreatePatientRequest request,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);

        String personalNumber = normalizeOptional(request.personalNumber());
        if (personalNumber != null
                && personRepository.existsByPersonalNumber(personalNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Personal number already exists"
            );
        }

        Employee primaryDoctor = resolvePrimaryDoctor(request.primaryDoctorId());

        Person person = new Person();
        person.setFirstName(request.firstName().trim());
        person.setLastName(request.lastName().trim());
        person.setPersonalNumber(personalNumber);
        person.setBirthDate(request.birthDate());
        person.setEmail(normalizeOptional(request.email()));
        person.setPhone(normalizeOptional(request.phone()));
        person.setAddress(normalizeOptional(request.address()));
        person = personRepository.save(person);

        Patient patient = new Patient();
        patient.setPerson(person);
        patient.setInsuranceCompany(normalizeOptional(request.insuranceCompany()));
        patient.setAllergies(normalizeOptional(request.allergies()));
        patient.setPrimaryDoctor(primaryDoctor);
        patient = patientRepository.save(patient);

        PatientRecord record = new PatientRecord();
        record.setPatient(patient);
        record.setRecordNumber(generateRecordNumber(patient.getId()));
        record.setCreatedAt(Instant.now());
        record.setNote(normalizeOptional(request.recordNote()));
        record = patientRecordRepository.save(record);

        auditService.logInTransaction(
                actor,
                null,
                AuditAction.PATIENT_CREATE,
                "Created patient and medical record",
                "patient",
                patient.getId(),
                true
        );

        return toDetailResponse(record);
    }

    @Transactional
    public PatientDetailResponse updatePatient(
            Long patientId,
            UpdatePatientRequest request,
            String actorUsername
    ) {
        AppUser actor = findActor(actorUsername);
        PatientRecord record = findRecordByPatientId(patientId);
        Patient patient = record.getPatient();
        Person person = patient.getPerson();

        String personalNumber = normalizeOptional(request.personalNumber());
        if (personalNumber != null
                && personRepository.existsByPersonalNumberAndIdNot(
                personalNumber,
                person.getId()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Personal number already exists"
            );
        }

        Employee primaryDoctor = resolvePrimaryDoctor(request.primaryDoctorId());

        person.setFirstName(request.firstName().trim());
        person.setLastName(request.lastName().trim());
        person.setPersonalNumber(personalNumber);
        person.setBirthDate(request.birthDate());
        person.setEmail(normalizeOptional(request.email()));
        person.setPhone(normalizeOptional(request.phone()));
        person.setAddress(normalizeOptional(request.address()));
        personRepository.save(person);

        patient.setInsuranceCompany(normalizeOptional(request.insuranceCompany()));
        patient.setAllergies(normalizeOptional(request.allergies()));
        patient.setPrimaryDoctor(primaryDoctor);
        patientRepository.save(patient);

        record.setNote(normalizeOptional(request.recordNote()));
        record = patientRecordRepository.save(record);

        auditService.logInTransaction(
                actor,
                null,
                AuditAction.PATIENT_UPDATE,
                "Updated patient and medical record",
                "patient",
                patient.getId(),
                true
        );

        return toDetailResponse(record);
    }

    @Transactional(readOnly = true)
    public List<DoctorOptionResponse> getDoctorOptions() {
        return employeeRepository.findAllOrderedByName()
                .stream()
                .map(emp -> new DoctorOptionResponse(
                        emp.getId(),
                        formatPersonName(emp.getPerson()),
                        emp.getPosition(),
                        emp.getClinic() != null ? emp.getClinic().getName() : null
                ))
                .toList();
    }

    private PatientRecord findRecordByPatientId(Long patientId) {
        return patientRecordRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient record not found"
                ));
    }

    private Employee resolvePrimaryDoctor(Long primaryDoctorId) {
        if (primaryDoctorId == null) {
            return null;
        }
        return employeeRepository.findById(primaryDoctorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Primary doctor not found"
                ));
    }

    private AppUser findActor(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));
    }

    private String generateRecordNumber(Long patientId) {
        String candidate = String.format("KAR-%06d", patientId);
        int suffix = 1;
        while (patientRecordRepository.existsByRecordNumber(candidate)) {
            candidate = String.format("KAR-%06d-%d", patientId, suffix++);
        }
        return candidate;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String formatPersonName(Person person) {
        if (person == null) {
            return null;
        }
        return person.getFirstName() + " " + person.getLastName();
    }

    private PatientSummaryResponse toSummaryResponse(PatientRecord record) {
        Patient patient = record.getPatient();
        Person person = patient.getPerson();
        Employee doctor = patient.getPrimaryDoctor();

        return new PatientSummaryResponse(
                patient.getId(),
                record.getId(),
                record.getRecordNumber(),
                person.getFirstName(),
                person.getLastName(),
                person.getPersonalNumber(),
                person.getBirthDate(),
                person.getPhone(),
                person.getEmail(),
                patient.getInsuranceCompany(),
                patient.getAllergies(),
                doctor != null ? formatPersonName(doctor.getPerson()) : null
        );
    }

    private PatientDetailResponse toDetailResponse(PatientRecord record) {
        Patient patient = record.getPatient();
        Person person = patient.getPerson();
        Employee doctor = patient.getPrimaryDoctor();

        return new PatientDetailResponse(
                patient.getId(),
                person.getId(),
                record.getId(),
                record.getRecordNumber(),
                record.getCreatedAt(),
                person.getFirstName(),
                person.getLastName(),
                person.getPersonalNumber(),
                person.getBirthDate(),
                person.getEmail(),
                person.getPhone(),
                person.getAddress(),
                patient.getInsuranceCompany(),
                patient.getAllergies(),
                record.getNote(),
                doctor != null ? doctor.getId() : null,
                doctor != null ? formatPersonName(doctor.getPerson()) : null
        );
    }
}
