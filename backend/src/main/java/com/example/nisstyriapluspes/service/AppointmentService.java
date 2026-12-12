package com.example.nisstyriapluspes.service;

import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AppointmentService {
    private final JdbcTemplate db;

    public AppointmentService(JdbcTemplate db) {
        this.db = db;
    }

    public record Booking(@NotNull Long patientId, @NotNull Long doctorId,
                          @NotNull OffsetDateTime startsAt, @NotNull OffsetDateTime endsAt) {}
    public record Doctor(Long id, String name, Long clinicId, String clinicName) {}
    public record Appointment(Long id, Long patientId, Long doctorId, String patientName,
                              String doctorName, String clinicName, OffsetDateTime startsAt,
                              OffsetDateTime endsAt, boolean cancelled) {}
    private record Actor(long personId, Long employeeId, Long clinicId, String role) {}

    private static final String DOCTORS = """
            SELECT e.id, concat(p.first_name, ' ', p.last_name) AS name,
                   c.id AS clinic_id, c.name AS clinic_name
            FROM employee e JOIN person p ON p.id = e.person_id
            JOIN clinic c ON c.id = e.clinic_id
            JOIN app_user u ON u.person_id = p.id AND u.enabled
            JOIN role r ON r.id = u.role_id
            WHERE r.name = 'DOCTOR'
            """;

    public List<Doctor> doctors(String username) {
        Actor actor = scheduler(username);
        if ("RECEPTIONIST".equals(actor.role())) {
            return db.query(DOCTORS + " ORDER BY name", (rs, row) -> doctor(rs));
        }
        return db.query(DOCTORS + " AND c.id = ? ORDER BY name",
                (rs, row) -> doctor(rs), actor.clinicId());
    }

    public List<Appointment> list(OffsetDateTime from, OffsetDateTime to, String username, boolean own) {
        validateInterval(from, to);
        Actor actor = actor(username);
        String sql = """
                SELECT a.*, concat(pp.first_name, ' ', pp.last_name) AS patient_name,
                       concat(dp.first_name, ' ', dp.last_name) AS doctor_name, c.name AS clinic_name
                FROM appointment a JOIN patient p ON p.id = a.patient_id
                JOIN person pp ON pp.id = p.person_id
                JOIN employee d ON d.id = a.doctor_id JOIN person dp ON dp.id = d.person_id
                JOIN clinic c ON c.id = a.clinic_id
                WHERE NOT a.cancelled AND a.starts_at < ? AND a.ends_at > ?
                """;
        List<Object> args = new ArrayList<>();
        args.add(to);
        args.add(from);
        if (own && "PATIENT".equals(actor.role())) {
            sql += " AND p.person_id = ?";
            args.add(actor.personId());
        } else if (!own && "DOCTOR".equals(actor.role())) {
            sql += " AND a.doctor_id = ?";
            args.add(actor.employeeId());
        } else if (!own && "NURSE".equals(actor.role())) {
            sql += " AND a.clinic_id = ?";
            args.add(actor.clinicId());
        } else if (own || !"RECEPTIONIST".equals(actor.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return db.query(sql + " ORDER BY a.starts_at, a.id", (rs, row) -> new Appointment(
                rs.getLong("id"), rs.getLong("patient_id"), rs.getLong("doctor_id"),
                rs.getString("patient_name"), rs.getString("doctor_name"), rs.getString("clinic_name"),
                rs.getObject("starts_at", OffsetDateTime.class), rs.getObject("ends_at", OffsetDateTime.class),
                rs.getBoolean("cancelled")), args.toArray());
    }

    @Transactional
    public void save(Long id, Booking booking, String username) {
        validateInterval(booking.startsAt(), booking.endsAt());
        Actor actor = scheduler(username);
        if (id != null) {
            lockAppointment(id, actor);
        }
        Doctor doctor = db.query(DOCTORS + " AND e.id = ? FOR UPDATE OF e",
                (rs, row) -> doctor(rs), booking.doctorId()).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        requireClinic(actor, doctor.clinicId());

        if (!Boolean.TRUE.equals(db.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM patient WHERE id = ?)", Boolean.class, booking.patientId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
        }
        // The employee row lock serializes availability checks for the same doctor.
        boolean overlap = Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM appointment
                    WHERE doctor_id = ? AND NOT cancelled AND starts_at < ? AND ends_at > ? AND id <> ?)
                """, Boolean.class, doctor.id(), booking.endsAt(), booking.startsAt(), id == null ? 0L : id));
        if (overlap) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Doctor already has an appointment");
        }
        if (id == null) {
            db.update("""
                    INSERT INTO appointment (patient_id, doctor_id, clinic_id, starts_at, ends_at)
                    VALUES (?, ?, ?, ?, ?)
                    """, booking.patientId(), doctor.id(), doctor.clinicId(), booking.startsAt(), booking.endsAt());
        } else {
            db.update("""
                    UPDATE appointment SET patient_id = ?, doctor_id = ?, clinic_id = ?, starts_at = ?, ends_at = ?
                    WHERE id = ?
                    """, booking.patientId(), doctor.id(), doctor.clinicId(), booking.startsAt(), booking.endsAt(), id);
        }
    }

    @Transactional
    public void cancel(long id, String username) {
        lockAppointment(id, scheduler(username));
        db.update("UPDATE appointment SET cancelled = TRUE WHERE id = ?", id);
    }

    private void lockAppointment(long id, Actor actor) {
        db.query("SELECT clinic_id, cancelled FROM appointment WHERE id = ? FOR UPDATE", rs -> {
            if (!rs.next()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
            }
            requireClinic(actor, rs.getLong("clinic_id"));
            if (rs.getBoolean("cancelled")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Appointment is cancelled");
            }
            return null;
        }, id);
    }

    private void requireClinic(Actor actor, Long clinicId) {
        if (!"RECEPTIONIST".equals(actor.role()) && !Objects.equals(actor.clinicId(), clinicId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private Actor scheduler(String username) {
        Actor actor = actor(username);
        if (!"RECEPTIONIST".equals(actor.role()) && !"NURSE".equals(actor.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }

    private Actor actor(String username) {
        return db.query("""
                SELECT u.person_id, e.id AS employee_id, e.clinic_id, r.name AS role_name
                FROM app_user u JOIN role r ON r.id = u.role_id
                LEFT JOIN employee e ON e.person_id = u.person_id
                WHERE u.username = ? AND u.enabled
                """, (rs, row) -> new Actor(rs.getLong("person_id"), rs.getObject("employee_id", Long.class),
                rs.getObject("clinic_id", Long.class), rs.getString("role_name")), username).stream()
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    private static Doctor doctor(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Doctor(rs.getLong("id"), rs.getString("name"), rs.getLong("clinic_id"),
                rs.getString("clinic_name"));
    }

    private static void validateInterval(OffsetDateTime startsAt, OffsetDateTime endsAt) {
        if (!startsAt.isBefore(endsAt)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid time interval");
        }
    }
}
