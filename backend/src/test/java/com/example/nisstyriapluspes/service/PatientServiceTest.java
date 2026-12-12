package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.patient.CreatePatientRequest;
import com.example.nisstyriapluspes.dto.patient.PatientDetailResponse;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Patient;
import com.example.nisstyriapluspes.entity.PatientRecord;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.PatientRecordRepository;
import com.example.nisstyriapluspes.repository.PatientRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PatientRecordRepository patientRecordRepository;

    @Mock
    private PersonRepository personRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private AuditService auditService;

    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientService = new PatientService(
                patientRepository,
                patientRecordRepository,
                personRepository,
                employeeRepository,
                appUserRepository,
                auditService
        );
    }

    @Test
    void createPatientRejectsDuplicatePersonalNumber() {
        AppUser actor = buildActor("receptionist", "RECEPTIONIST");
        when(appUserRepository.findByUsername("receptionist"))
                .thenReturn(Optional.of(actor));
        when(personRepository.existsByPersonalNumber("855412/0001"))
                .thenReturn(true);

        CreatePatientRequest request = new CreatePatientRequest(
                "Anna",
                "Bieliková",
                "855412/0001",
                LocalDate.of(1985, 4, 12),
                null,
                null,
                null,
                "Dôvera",
                "Peľ tráv",
                null,
                null
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> patientService.createPatient(request, "receptionist")
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(patientRepository);
    }

    @Test
    void createPatientGeneratesMedicalRecordNumberAndAuditsCreation() {
        AppUser actor = buildActor("doctor", "DOCTOR");
        when(appUserRepository.findByUsername("doctor"))
                .thenReturn(Optional.of(actor));
        when(personRepository.existsByPersonalNumber("900101/0002"))
                .thenReturn(false);

        when(personRepository.save(any(Person.class)))
                .thenAnswer(inv -> {
                    Person p = inv.getArgument(0);
                    Person saved = new Person() {
                        @Override
                        public Long getId() {
                            return 11L;
                        }
                    };
                    saved.setFirstName(p.getFirstName());
                    saved.setLastName(p.getLastName());
                    saved.setPersonalNumber(p.getPersonalNumber());
                    saved.setBirthDate(p.getBirthDate());
                    return saved;
                });

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(inv -> {
                    Patient pt = inv.getArgument(0);
                    Patient saved = new Patient() {
                        @Override
                        public Long getId() {
                            return 3L;
                        }
                    };
                    saved.setPerson(pt.getPerson());
                    saved.setInsuranceCompany(pt.getInsuranceCompany());
                    saved.setAllergies(pt.getAllergies());
                    return saved;
                });

        when(patientRecordRepository.existsByRecordNumber("KAR-000003"))
                .thenReturn(false);

        when(patientRecordRepository.save(any(PatientRecord.class)))
                .thenAnswer(inv -> {
                    PatientRecord pr = inv.getArgument(0);
                    PatientRecord saved = new PatientRecord() {
                        @Override
                        public Long getId() {
                            return 9L;
                        }
                    };
                    saved.setPatient(pr.getPatient());
                    saved.setRecordNumber(pr.getRecordNumber());
                    saved.setCreatedAt(pr.getCreatedAt());
                    saved.setNote(pr.getNote());
                    return saved;
                });

        CreatePatientRequest request = new CreatePatientRequest(
                "Martin",
                "Králik",
                "900101/0002",
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                "VšZP",
                "Penicilín",
                "Nový pacient",
                null
        );

        PatientDetailResponse created =
                patientService.createPatient(request, "doctor");

        assertEquals(3L, created.id());
        assertEquals("KAR-000003", created.recordNumber());
        assertEquals("Penicilín", created.allergies());

        verify(auditService).logInTransaction(
                eq(actor),
                isNull(),
                eq(AuditAction.PATIENT_CREATE),
                anyString(),
                eq("patient"),
                eq(3L),
                eq(true)
        );
    }

    @Test
    void getPatientLogsMedicalRecordViewAudit() {
        AppUser actor = buildActor("nurse", "NURSE");
        Person person = new Person() {
            @Override
            public Long getId() {
                return 20L;
            }
        };
        person.setFirstName("Anna");
        person.setLastName("Bieliková");

        Patient patient = new Patient() {
            @Override
            public Long getId() {
                return 4L;
            }
        };
        patient.setPerson(person);

        PatientRecord record = new PatientRecord() {
            @Override
            public Long getId() {
                return 15L;
            }
        };
        record.setPatient(patient);
        record.setRecordNumber("KAR-000004");
        record.setCreatedAt(Instant.now());

        when(appUserRepository.findByUsername("nurse"))
                .thenReturn(Optional.of(actor));
        when(patientRecordRepository.findByPatientId(4L))
                .thenReturn(Optional.of(record));

        PatientDetailResponse detail = patientService.getPatient(4L, "nurse");

        assertEquals("KAR-000004", detail.recordNumber());
        verify(auditService).log(
                eq(actor),
                isNull(),
                eq(AuditAction.PATIENT_RECORD_VIEW),
                anyString(),
                eq("patient_record"),
                eq(15L),
                eq(true)
        );
    }

    private AppUser buildActor(String username, String roleName) {
        Person person = new Person();
        person.setFirstName("Test");
        person.setLastName("Actor");

        Role role = new Role();
        role.setName(roleName);

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPerson(person);
        user.setRole(role);
        user.setEnabled(true);
        return user;
    }
}
