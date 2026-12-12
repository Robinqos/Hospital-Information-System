import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { PatientService } from '../../../core/services/patient.service';
import {
  DoctorOption,
  PatientUpsertRequest
} from '../../../shared/models/patient.model';

@Component({
  selector: 'app-patient-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './patient-form.html',
  styleUrl: './patient-form.scss'
})
export class PatientForm implements OnInit {

  private readonly patientService = inject(PatientService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly patientId = signal<number | null>(null);
  readonly isEditMode = computed(() => this.patientId() !== null);

  readonly loading = signal<boolean>(false);
  readonly saving = signal<boolean>(false);
  readonly errorMessage = signal<string>('');
  readonly doctorOptions = signal<DoctorOption[]>([]);

  readonly form = this.fb.nonNullable.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    personalNumber: ['', [Validators.maxLength(11)]],
    birthDate: [''],
    insuranceCompany: ['', [Validators.maxLength(100)]],
    primaryDoctorId: [''],
    email: ['', [Validators.email, Validators.maxLength(255)]],
    phone: ['', [Validators.maxLength(30)]],
    address: ['', [Validators.maxLength(1000)]],
    allergies: ['', [Validators.maxLength(2000)]],
    recordNote: ['', [Validators.maxLength(2000)]]
  });

  ngOnInit(): void {
    this.loadDoctors();

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      const parsed = Number(idParam);
      if (!Number.isNaN(parsed) && parsed > 0) {
        this.patientId.set(parsed);
        this.loadExistingPatient(parsed);
      }
    }
  }

  onSubmit(): void {
    this.errorMessage.set('');

    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload: PatientUpsertRequest = {
      firstName: raw.firstName.trim(),
      lastName: raw.lastName.trim(),
      personalNumber: this.toNullable(raw.personalNumber),
      birthDate: this.toNullable(raw.birthDate),
      insuranceCompany: this.toNullable(raw.insuranceCompany),
      primaryDoctorId: raw.primaryDoctorId ? Number(raw.primaryDoctorId) : null,
      email: this.toNullable(raw.email),
      phone: this.toNullable(raw.phone),
      address: this.toNullable(raw.address),
      allergies: this.toNullable(raw.allergies),
      recordNote: this.toNullable(raw.recordNote)
    };

    this.saving.set(true);

    const id = this.patientId();
    const request$ =
      id !== null
        ? this.patientService.updatePatient(id, payload)
        : this.patientService.createPatient(payload);

    request$
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false))
      )
      .subscribe({
        next: saved => {
          this.router.navigate(['/patients', saved.id]);
        },
        error: (err: HttpErrorResponse) => {
          if (err.status === 409) {
            this.errorMessage.set(
              'Pacient so zadaným rodným číslom už v systéme existuje.'
            );
          } else if (err.status === 400) {
            this.errorMessage.set(
              'Skontrolujte prosím vyplnené údaje formulára.'
            );
          } else {
            this.errorMessage.set(
              'Nepodarilo sa uložiť kartu pacienta. Skúste to znova.'
            );
          }
        }
      });
  }

  private loadDoctors(): void {
    this.patientService
      .getDoctorOptions()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: options => this.doctorOptions.set(options)
      });
  }

  private loadExistingPatient(id: number): void {
    this.loading.set(true);

    this.patientService
      .getPatient(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: patient => {
          this.form.patchValue({
            firstName: patient.firstName,
            lastName: patient.lastName,
            personalNumber: patient.personalNumber ?? '',
            birthDate: patient.birthDate ?? '',
            insuranceCompany: patient.insuranceCompany ?? '',
            primaryDoctorId:
              patient.primaryDoctorId !== null
                ? String(patient.primaryDoctorId)
                : '',
            email: patient.email ?? '',
            phone: patient.phone ?? '',
            address: patient.address ?? '',
            allergies: patient.allergies ?? '',
            recordNote: patient.recordNote ?? ''
          });
        },
        error: () => {
          this.errorMessage.set('Nepodarilo sa načítať údaje karty pacienta.');
        }
      });
  }

  private toNullable(value: string): string | null {
    const trimmed = value.trim();
    return trimmed.length > 0 ? trimmed : null;
  }
}
