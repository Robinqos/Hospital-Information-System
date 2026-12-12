package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.service.AppointmentService;
import com.example.nisstyriapluspes.service.AppointmentService.Appointment;
import com.example.nisstyriapluspes.service.AppointmentService.Booking;
import com.example.nisstyriapluspes.service.AppointmentService.Doctor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AppointmentController {

    private final AppointmentService appointments;

    public AppointmentController(AppointmentService appointments) {
        this.appointments = appointments;
    }

    @GetMapping("/appointments")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public List<Appointment> list(
            @RequestParam OffsetDateTime from, @RequestParam OffsetDateTime to,
            Authentication user
    ) {
        return appointments.list(from, to, user.getName(), false);
    }

    @GetMapping("/me/appointments")
    @PreAuthorize("hasRole('PATIENT')")
    public List<Appointment> own(
            @RequestParam OffsetDateTime from, @RequestParam OffsetDateTime to,
            Authentication user
    ) {
        return appointments.list(from, to, user.getName(), true);
    }

    @GetMapping("/appointments/doctors")
    @PreAuthorize("hasAnyRole('NURSE', 'RECEPTIONIST')")
    public List<Doctor> doctors(Authentication user) {
        return appointments.doctors(user.getName());
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('NURSE', 'RECEPTIONIST')")
    public void create(@Valid @RequestBody Booking booking, Authentication user) {
        appointments.save(null, booking, user.getName());
    }

    @PutMapping("/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('NURSE', 'RECEPTIONIST')")
    public void move(@PathVariable Long id, @Valid @RequestBody Booking booking, Authentication user) {
        appointments.save(id, booking, user.getName());
    }

    @PostMapping("/appointments/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('NURSE', 'RECEPTIONIST')")
    public void cancel(@PathVariable Long id, Authentication user) {
        appointments.cancel(id, user.getName());
    }
}
