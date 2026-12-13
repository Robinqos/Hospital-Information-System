package com.example.nisstyriapluspes.config;

import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Clinic;
import com.example.nisstyriapluspes.entity.Diagnosis;
import com.example.nisstyriapluspes.entity.Employee;
import com.example.nisstyriapluspes.entity.Examination;
import com.example.nisstyriapluspes.entity.ExaminationType;
import com.example.nisstyriapluspes.entity.Patient;
import com.example.nisstyriapluspes.entity.PatientRecord;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.entity.Referral;
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.enums.ExaminationStatus;
import com.example.nisstyriapluspes.enums.ReferralExaminationCategory;
import com.example.nisstyriapluspes.enums.ReferralStatus;
import com.example.nisstyriapluspes.enums.ReferralUrgency;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.ClinicRepository;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.ExaminationRepository;
import com.example.nisstyriapluspes.repository.ExaminationTypeRepository;
import com.example.nisstyriapluspes.repository.PatientRecordRepository;
import com.example.nisstyriapluspes.repository.PatientRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import com.example.nisstyriapluspes.repository.ReferralRepository;
import com.example.nisstyriapluspes.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
@Order(2)
@ConditionalOnProperty(
        name = "app.seed.enabled",
        havingValue = "true"
)
public class DataInitializer implements CommandLineRunner {

    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final AppUserRepository appUserRepository;
    private final ClinicRepository clinicRepository;
    private final EmployeeRepository employeeRepository;
    private final PatientRepository patientRepository;
    private final PatientRecordRepository patientRecordRepository;
    private final ExaminationRepository examinationRepository;
    private final ExaminationTypeRepository examinationTypeRepository;
    private final ReferralRepository referralRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            PersonRepository personRepository,
            RoleRepository roleRepository,
            AppUserRepository appUserRepository,
            ClinicRepository clinicRepository,
            EmployeeRepository employeeRepository,
            PatientRepository patientRepository,
            PatientRecordRepository patientRecordRepository,
            ExaminationRepository examinationRepository,
            ExaminationTypeRepository examinationTypeRepository,
            ReferralRepository referralRepository,
            DiagnosisRepository diagnosisRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.appUserRepository = appUserRepository;
        this.clinicRepository = clinicRepository;
        this.employeeRepository = employeeRepository;
        this.patientRepository = patientRepository;
        this.patientRecordRepository = patientRecordRepository;
        this.examinationRepository = examinationRepository;
        this.examinationTypeRepository = examinationTypeRepository;
        this.referralRepository = referralRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        createUser("admin", "Admin123!",
                "Test", "Admin", "ADMIN");

        AppUser doctorUser = createUser("doctor", "Doctor123!",
                "Ján", "Kováč", "DOCTOR");

        AppUser nurseUser = createUser("nurse", "Nurse123!",
                "Mária", "Horváthová", "NURSE");

        createUser("receptionist", "Receptionist123!",
                "Test", "Receptionist", "RECEPTIONIST");

        AppUser patientUser = createUser("patient", "Patient123!",
                "Peter", "Novák", "PATIENT");

        createUser("pharmacist", "Pharmacist123!",
                "Test", "Pharmacist", "PHARMACIST");

        Clinic generalClinic = ensureClinic(
                "Všeobecná interná ambulancia",
                "Vnútorné lekárstvo",
                " Špitálska 12, 010 01 Žilina".trim()
        );

        Employee doctorEmployee = ensureEmployee(
                doctorUser.getPerson(),
                generalClinic,
                "Lekár"
        );

        ensureEmployee(
                nurseUser.getPerson(),
                generalClinic,
                "Zdravotná sestra"
        );

        PatientRecord patientRecord = ensurePatientAndRecord(
                patientUser.getPerson(),
                "VšZP",
                "Penicilín (kožná reakcia)",
                "Fiktívny ukážkový pacient s používateľským účtom.",
                doctorEmployee
        );

        PatientRecord fictionalRecord = seedFictionalPatientWithoutAccount(
                "Anna",
                "Bieliková",
                "855412/0001",
                LocalDate.of(1985, 4, 12),
                "Dôvera",
                "Peľ tráv, ibuprofen",
                "Sledovaná pre sezónne respiračné ťažkosti (fiktívne dáta).",
                doctorEmployee
        );

        Clinic cardiologyClinic = ensureClinic(
                "Kardiologická ambulancia",
                "Kardiológia",
                "Nemocničná 2, 010 01 Žilina"
        );
        Clinic laboratoryClinic = ensureClinic(
                "Laboratórium klinickej biochémie",
                "Laboratórne vyšetrenia",
                "Nemocničná 4, 010 01 Žilina"
        );

        ExaminationType cardiologyType = ensureExaminationType(
                "SPEC-CARD-ECHO",
                "Echokardiografické vyšetrenie",
                ReferralExaminationCategory.SPECIALIST,
                cardiologyClinic
        );
        ExaminationType laboratoryType = ensureExaminationType(
                "LAB-BIO-CBC",
                "Laboratórny krvný rozbor",
                ReferralExaminationCategory.LABORATORY,
                laboratoryClinic
        );

        seedReferral(
                patientRecord,
                doctorEmployee,
                cardiologyType,
                cardiologyClinic,
                "Kontrola dýchavice pri námahe",
                "Fiktívne dáta – pacient udáva dusenie pri zvyšenej záťaži.",
                ReferralUrgency.FAST,
                LocalDate.now().plusDays(7)
        );
        seedReferral(
                fictionalRecord,
                doctorEmployee,
                laboratoryType,
                laboratoryClinic,
                "Kontrola krvného obrazu",
                "Fiktívne laboratorné vyšetrenie.",
                ReferralUrgency.PLANNED,
                LocalDate.now().plusDays(14)
        );
    }

    private AppUser createUser(
            String username,
            String password,
            String firstName,
            String lastName,
            String roleName
    ) {
        return appUserRepository.findByUsername(username)
                .orElseGet(() -> {
                    Role role = roleRepository.findByName(roleName)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Role not found: " + roleName));

                    Person person = new Person();
                    person.setFirstName(firstName);
                    person.setLastName(lastName);
                    person = personRepository.save(person);

                    AppUser appUser = new AppUser();
                    appUser.setPerson(person);
                    appUser.setRole(role);
                    appUser.setUsername(username);
                    appUser.setPasswordHash(passwordEncoder.encode(password));
                    appUser.setEnabled(true);

                    return appUserRepository.save(appUser);
                });
    }

    private Clinic ensureClinic(
            String name,
            String specialty,
            String address
    ) {
        return clinicRepository.findByName(name)
                .orElseGet(() -> {
                    Clinic clinic = new Clinic();
                    clinic.setName(name);
                    clinic.setSpecialty(specialty);
                    clinic.setAddress(address);
                    return clinicRepository.save(clinic);
                });
    }

    private Employee ensureEmployee(
            Person person,
            Clinic clinic,
            String position
    ) {
        return employeeRepository.findByPersonId(person.getId())
                .orElseGet(() -> {
                    Employee employee = new Employee();
                    employee.setPerson(person);
                    employee.setClinic(clinic);
                    employee.setPosition(position);
                    return employeeRepository.save(employee);
                });
    }

    private PatientRecord ensurePatientAndRecord(
            Person person,
            String insuranceCompany,
            String allergies,
            String recordNote,
            Employee primaryDoctor
    ) {
        Patient patient = patientRepository.findByPersonId(person.getId())
                .orElseGet(() -> {
                    Patient created = new Patient();
                    created.setPerson(person);
                    created.setInsuranceCompany(insuranceCompany);
                    created.setAllergies(allergies);
                    created.setPrimaryDoctor(primaryDoctor);
                    return patientRepository.save(created);
                });

        return patientRecordRepository.findByPatientId(patient.getId())
                .orElseGet(() -> {
                    PatientRecord record = new PatientRecord();
                    record.setPatient(patient);
                    record.setRecordNumber(
                            String.format("KAR-%06d", patient.getId())
                    );
                    record.setCreatedAt(Instant.now());
                    record.setNote(recordNote);
                    return patientRecordRepository.save(record);
                });
    }

    private PatientRecord seedFictionalPatientWithoutAccount(
            String firstName,
            String lastName,
            String personalNumber,
            LocalDate birthDate,
            String insuranceCompany,
            String allergies,
            String note,
            Employee primaryDoctor
    ) {
        if (personRepository.existsByPersonalNumber(personalNumber)) {
            return patientRecordRepository.findByPatientId(
                            patientRepository.findByPersonId(
                                    personRepository.findByPersonalNumber(personalNumber).orElseThrow().getId()
                            ).orElseThrow().getId()
                    )
                    .orElseThrow();
        }

        Person person = new Person();
        person.setFirstName(firstName);
        person.setLastName(lastName);
        person.setPersonalNumber(personalNumber);
        person.setBirthDate(birthDate);
        person.setPhone("+421900123456");
        person.setAddress("Hlavná 1, 010 01 Žilina");
        person = personRepository.save(person);

        return ensurePatientAndRecord(
                person,
                insuranceCompany,
                allergies,
                note,
                primaryDoctor
        );
    }

    private ExaminationType ensureExaminationType(
            String code,
            String name,
            ReferralExaminationCategory category,
            Clinic defaultClinic
    ) {
        return examinationTypeRepository.findByCodeIgnoreCase(code)
                .orElseGet(() -> {
                    ExaminationType type = new ExaminationType();
                    type.setCode(code);
                    type.setName(name);
                    type.setCategory(category);
                    type.setDefaultClinic(defaultClinic);
                    return examinationTypeRepository.save(type);
                });
    }

    private void seedReferral(
            PatientRecord record,
            Employee doctor,
            ExaminationType examinationType,
            Clinic targetClinic,
            String reason,
            String clinicalInformation,
            ReferralUrgency urgency,
            LocalDate preferredDate
    ) {
        Examination examination = examinationRepository
                .findFirstByPatientRecordIdOrderByExaminedAtDesc(record.getId())
                .orElseGet(() -> {
                    Examination created = new Examination();
                    created.setPatientRecord(record);
                    created.setDoctor(doctor);
                    created.setExaminedAt(Instant.now());
                    created.setDescription("Fiktívne kontrolné vyšetrenie.");
                    created.setFinding("Na účely ukážkových dát.");
                    created.setStatus(ExaminationStatus.CLOSED);

                    Diagnosis diagnosis = diagnosisRepository.findAll().stream()
                            .filter(Diagnosis::isSelectable)
                            .findFirst()
                            .orElse(null);
                    if (diagnosis != null) {
                        created.setDiagnoses(Set.of(diagnosis));
                    }
                    return examinationRepository.save(created);
                });

        if (examination.getDiagnoses().isEmpty()) {
            return;
        }
        if (referralRepository.existsByExaminationIdAndReason(
                examination.getId(),
                reason
        )) {
            return;
        }

        Referral referral = new Referral();
        referral.setExamination(examination);
        referral.setPatient(record.getPatient());
        referral.setRequestingDoctor(doctor);
        referral.setExaminationType(examinationType);
        referral.setTargetClinic(targetClinic);
        referral.setReason(reason);
        referral.setClinicalInformation(clinicalInformation);
        referral.setUrgency(urgency);
        referral.setPreferredDate(preferredDate);
        referral.setStatus(ReferralStatus.CREATED);
        referral.setDiagnoses(
                new LinkedHashSet<>(examination.getDiagnoses())
        );
        referralRepository.save(referral);
    }
}
