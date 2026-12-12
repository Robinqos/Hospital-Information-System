package com.example.nisstyriapluspes.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(3)
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class AppointmentTestDataInitializer implements CommandLineRunner {

    private final JdbcTemplate db;
    private final PasswordEncoder passwords;

    public AppointmentTestDataInitializer(JdbcTemplate db, PasswordEncoder passwords) {
        this.db = db;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public void run(String... args) {
        long clinicId = secondClinic();
        long doctor = personForAccount("diar_doctor", "Lekar", "DOCTOR");
        ensureEmployee(doctor, clinicId, "Lekár");
        long doctorId = db.queryForObject(
                "SELECT id FROM employee WHERE person_id = ?", Long.class, doctor);

        long nurse = personForAccount("diar_nurse", "Sestra", "NURSE");
        ensureEmployee(nurse, clinicId, "Zdravotná sestra");

        long patient = personForAccount("diar_patient", "Pacient", "PATIENT");
        db.update("""
                INSERT INTO patient (person_id, primary_doctor_id)
                VALUES (?, ?)
                ON CONFLICT (person_id) DO NOTHING
                """, patient, doctorId);
        db.update("""
                INSERT INTO patient_record (patient_id, record_number)
                SELECT id, 'KAR-' || lpad(id::text, greatest(6, length(id::text)), '0')
                FROM patient WHERE person_id = ?
                ON CONFLICT (patient_id) DO NOTHING
                """, patient);
    }

    private void ensureEmployee(long personId, long clinicId, String position) {
        db.update("""
                INSERT INTO employee (person_id, clinic_id, position)
                VALUES (?, ?, ?)
                ON CONFLICT (person_id) DO NOTHING
                """, personId, clinicId, position);
    }

    private long secondClinic() {
        return db.query("SELECT id FROM clinic WHERE name = ? ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong(1), "Testovacia ambulancia B").stream().findFirst()
                .orElseGet(() -> db.queryForObject(
                        "INSERT INTO clinic (name) VALUES (?) RETURNING id",
                        Long.class, "Testovacia ambulancia B"));
    }

    private long personForAccount(String username, String lastName, String role) {
        return db.query("""
                SELECT u.person_id
                FROM app_user u JOIN role r ON r.id = u.role_id
                WHERE u.username = ? AND r.name = ?
                """, (rs, row) -> rs.getLong(1), username, role).stream().findFirst()
                .orElseGet(() -> {
                    long personId = db.queryForObject("""
                            INSERT INTO person (first_name, last_name)
                            VALUES ('Test', ?) RETURNING id
                            """, Long.class, lastName);
                    db.update("""
                            INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
                            VALUES (?, (SELECT id FROM role WHERE name = ?), ?, ?, TRUE)
                            """, personId, role, username, passwords.encode("DiarTest123!"));
                    return personId;
                });
    }
}
