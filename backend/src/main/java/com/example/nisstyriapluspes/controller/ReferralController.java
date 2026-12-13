package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.referral.CreateReferralRequest;
import com.example.nisstyriapluspes.dto.referral.ExaminationTypeResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralClinicResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralPatientResponse;
import com.example.nisstyriapluspes.dto.referral.ReferralResponse;
import com.example.nisstyriapluspes.dto.referral.UpdateReferralStatusRequest;
import com.example.nisstyriapluspes.enums.ReferralStatus;
import com.example.nisstyriapluspes.service.ReferralService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReferralController {

    private final ReferralService referralService;

    public ReferralController(ReferralService referralService) {
        this.referralService = referralService;
    }

    @GetMapping("/referral-types")
    @PreAuthorize("hasAnyRole('DOCTOR', 'PATIENT')")
    public List<ExaminationTypeResponse> getTypes() {
        return referralService.getExaminationTypes();
    }

    @GetMapping("/referral-clinics")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<ReferralClinicResponse> getClinics() {
        return referralService.getClinics();
    }

    @GetMapping("/referrals")
    @PreAuthorize("hasRole('DOCTOR')")
    public PagedModel<ReferralResponse> getReferrals(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) ReferralStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {
        Page<ReferralResponse> referrals = referralService.getReferrals(
                search, status, page, size, authentication.getName()
        );
        return new PagedModel<>(referrals);
    }

    @GetMapping("/referrals/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'PATIENT')")
    public ReferralResponse getReferral(
            @PathVariable("id") Long id,
            Authentication authentication
    ) {
        return referralService.getReferral(id, authentication.getName());
    }

    @PostMapping("/referrals")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ReferralResponse> createReferral(
            @Valid @RequestBody CreateReferralRequest request,
            Authentication authentication
    ) {
        ReferralResponse created = referralService.createReferral(
                request,
                authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/referrals/{id}/status")
    @PreAuthorize("hasRole('DOCTOR')")
    public ReferralResponse updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateReferralStatusRequest request,
            Authentication authentication
    ) {
        return referralService.updateStatus(
                id,
                request,
                authentication.getName()
        );
    }

    @GetMapping("/me/referrals")
    @PreAuthorize("hasRole('PATIENT')")
    public PagedModel<ReferralPatientResponse> getOwnReferrals(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {
        Page<ReferralPatientResponse> referrals = referralService.getOwnReferrals(
                page,
                size,
                authentication.getName()
        );
        return new PagedModel<>(referrals);
    }
}
