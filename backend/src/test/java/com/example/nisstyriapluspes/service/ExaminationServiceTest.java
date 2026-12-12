package com.example.nisstyriapluspes.service;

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
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.enums.DiagnosisNodeType;
import com.example.nisstyriapluspes.enums.ExaminationStatus;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.DiagnosisRepository;
import com.example.nisstyriapluspes.repository.EmployeeRepository;
import com.example.nisstyriapluspes.repository.ExaminationRepository;
import com.example.nisstyriapluspes.repository.PatientRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExaminationServiceTest {

    @Mock
    private ExaminationRepository examinationRepository;

    @Mock
    private PatientRecordRepository patientRecordRepository;

    @Mock
    private DiagnosisRepository diagnosisRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private AuditService auditService;

    private ExaminationService examinationService;

    @BeforeEach
    void setUp() {
        DiagnosisService diagnosisService =
                new DiagnosisService(diagnosisRepository);
        examinationService = new ExaminationService(
                examinationRepository,
                patientRecordRepository,
                diagnosisRepository,
                employeeRepository,
                appUserRepository,
                diagnosisService,
                auditService
        );
    }

    @Test
    void createExaminationRejectsNonDoctorRole() {
        AppUser nurseUser = buildUser("nurse", "NURSE", 2L, "Mária", "Horváthová");
        when(appUserRepository.findByUsername("nurse"))
                .thenReturn(Optional.of(nurseUser));

        CreateExaminationRequest request = new CreateExaminationRequest(
                "Kašeľ a bolesť hrdla",
                "Hrdlo začervenané",
                ExaminationStatus.OPEN,
                List.of(10L)
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> examinationService.createExamination(1L, request, "nurse")
        );

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(examinationRepository);
    }

    @Test
    void createExaminationRejectsNonSelectableMkch10GroupCode() {
        AppUser doctorUser = buildUser("doctor", "DOCTOR", 1L, "Ján", "Kováč");
        Employee doctorEmployee = buildEmployee(5L, doctorUser.getPerson());
        PatientRecord record = buildPatientRecord(7L, 1L);
        Diagnosis groupHeader = buildDiagnosis(
                99L,
                "J06.-",
                "Akútne infekcie horných dýchacích ciest",
                DiagnosisNodeType.CATEGORY,
                false
        );

        when(appUserRepository.findByUsername("doctor"))
                .thenReturn(Optional.of(doctorUser));
        when(employeeRepository.findByPersonId(1L))
                .thenReturn(Optional.of(doctorEmployee));
        when(patientRecordRepository.findByPatientId(1L))
                .thenReturn(Optional.of(record));
        when(diagnosisRepository.findAllById(Set.of(99L)))
                .thenReturn(List.of(groupHeader));

        CreateExaminationRequest request = new CreateExaminationRequest(
                "Bolesť hrdla",
                "Objektívny nález v norme",
                ExaminationStatus.OPEN,
                List.of(99L)
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> examinationService.createExamination(1L, request, "doctor")
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(examinationRepository, never()).save(any());
    }

    @Test
    void createExaminationSavesRecordAndLogsAuditInTransaction() {
        AppUser doctorUser = buildUser("doctor", "DOCTOR", 1L, "Ján", "Kováč");
        Employee doctorEmployee = buildEmployee(5L, doctorUser.getPerson());
        PatientRecord record = buildPatientRecord(7L, 1L);
        Diagnosis selectableDiagnosis = buildDiagnosis(
                100L,
                "J06.0",
                "Akútna laryngofaryngitída",
                DiagnosisNodeType.SUBCATEGORY,
                true
        );

        when(appUserRepository.findByUsername("doctor"))
                .thenReturn(Optional.of(doctorUser));
        when(employeeRepository.findByPersonId(1L))
                .thenReturn(Optional.of(doctorEmployee));
        when(patientRecordRepository.findByPatientId(1L))
                .thenReturn(Optional.of(record));
        when(diagnosisRepository.findAllById(Set.of(100L)))
                .thenReturn(List.of(selectableDiagnosis));

        when(examinationRepository.save(any(Examination.class)))
                .thenAnswer(invocation -> {
                    Examination arg = invocation.getArgument(0);
                    Examination saved = new Examination() {
                        @Override
                        public Long getId() {
                            return 42L;
                        }
                    };
                    saved.setPatientRecord(arg.getPatientRecord());
                    saved.setDoctor(arg.getDoctor());
                    saved.setExaminedAt(arg.getExaminedAt());
                    saved.setDescription(arg.getDescription());
                    saved.setFinding(arg.getFinding());
                    saved.setStatus(arg.getStatus());
                    saved.setDiagnoses(arg.getDiagnoses());
                    return saved;
                });

        CreateExaminationRequest request = new CreateExaminationRequest(
                "Teplota 38.2 °C, zachrípnutie",
                "Sliznica hltana hyperemická",
                ExaminationStatus.OPEN,
                List.of(100L)
        );

        ExaminationResponse response = examinationService.createExamination(
                1L,
                request,
                "doctor"
        );

        assertEquals(42L, response.id());
        assertEquals("OPEN", response.status());
        assertEquals(1, response.diagnoses().size());
        assertEquals("J06.0", response.diagnoses().get(0).code());

        verify(auditService).logInTransaction(
                eq(doctorUser),
                isNull(),
                eq(AuditAction.EXAMINATION_CREATE),
                anyString(),
                eq("examination"),
                eq(42L),
                eq(true)
        );
    }

    @Test
    void updateExaminationRejectsModifyingClosedExamination() {
        AppUser doctorUser = buildUser("doctor", "DOCTOR", 1L, "Ján", "Kováč");
        Employee doctorEmployee = buildEmployee(5L, doctorUser.getPerson());
        PatientRecord record = buildPatientRecord(7L, 1L);

        Examination closedExam = new Examination() {
            @Override
            public Long getId() {
                return 55L;
            }
        };
        closedExam.setPatientRecord(record);
        closedExam.setDoctor(doctorEmployee);
        closedExam.setExaminedAt(Instant.now());
        closedExam.setDescription("Pôvodný popis");
        closedExam.setStatus(ExaminationStatus.CLOSED);

        when(appUserRepository.findByUsername("doctor"))
                .thenReturn(Optional.of(doctorUser));
        when(examinationRepository.findDetailedById(55L))
                .thenReturn(Optional.of(closedExam));

        UpdateExaminationRequest request = new UpdateExaminationRequest(
                "Pokus o prepis uzavretého záznamu",
                "Nový nález",
                ExaminationStatus.CLOSED,
                List.of(100L)
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> examinationService.updateExamination(55L, request, "doctor")
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(examinationRepository, never()).save(any());
    }

    @Test
    void getPatientExaminationsLogsMedicalRecordReadAudit() {
        AppUser nurseUser = buildUser("nurse", "NURSE", 2L, "Mária", "Horváthová");
        PatientRecord record = buildPatientRecord(7L, 1L);

        when(appUserRepository.findByUsername("nurse"))
                .thenReturn(Optional.of(nurseUser));
        when(patientRecordRepository.findByPatientId(1L))
                .thenReturn(Optional.of(record));
        when(examinationRepository.findByPatientRecordIdOrderByExaminedAtDesc(7L))
                .thenReturn(List.of());

        List<ExaminationResponse> result =
                examinationService.getPatientExaminations(1L, "nurse");

        assertTrue(result.isEmpty());
        verify(auditService).log(
                eq(nurseUser),
                isNull(),
                eq(AuditAction.EXAMINATION_VIEW),
                anyString(),
                eq("patient_record"),
                eq(7L),
                eq(true)
        );
    }

    private AppUser buildUser(
            String username,
            String roleName,
            Long personId,
            String firstName,
            String lastName
    ) {
        Person person = new Person() {
            @Override
            public Long getId() {
                return personId;
            }
        };
        person.setFirstName(firstName);
        person.setLastName(lastName);

        Role role = new Role();
        role.setName(roleName);

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPerson(person);
        user.setRole(role);
        user.setEnabled(true);
        return user;
    }

    private Employee buildEmployee(Long id, Person person) {
        Employee employee = new Employee() {
            @Override
            public Long getId() {
                return id;
            }
        };
        employee.setPerson(person);
        employee.setPosition("Lekár");
        return employee;
    }

    private PatientRecord buildPatientRecord(Long recordId, Long patientId) {
        Person person = new Person() {
            @Override
            public Long getId() {
                return 30L;
            }
        };
        person.setFirstName("Peter");
        person.setLastName("Novák");

        Patient patient = new Patient() {
            @Override
            public Long getId() {
                return patientId;
            }
        };
        patient.setPerson(person);

        PatientRecord record = new PatientRecord() {
            @Override
            public Long getId() {
                return recordId;
            }
        };
        record.setPatient(patient);
        record.setRecordNumber("KAR-000001");
        record.setCreatedAt(Instant.now());
        return record;
    }

    private Diagnosis buildDiagnosis(
            Long id,
            String code,
            String name,
            DiagnosisNodeType nodeType,
            boolean selectable
    ) {
        Diagnosis diagnosis = new Diagnosis() {
            @Override
            public Long getId() {
                return id;
            }
        };
        diagnosis.setCode(code);
        diagnosis.setName(name);
        diagnosis.setChapterCode("J00-J99");
        diagnosis.setChapterName("X. kapitola - Choroby dýchacej sústavy (J00-J99)");
        diagnosis.setNodeType(nodeType);
        diagnosis.setSelectable(selectable);
        return diagnosis;
    }
}
