import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';
import { ReferralService } from '../../core/services/referral.service';
import { ExaminationService } from '../../core/services/examination.service';
import { PatientService } from '../../core/services/patient.service';
import { DiagnosisItem } from '../../shared/models/diagnosis.model';
import { ExaminationItem } from '../../shared/models/examination.model';
import {
  ExaminationType,
  ReferralClinic,
  ReferralItem,
  ReferralPatientItem,
  ReferralStatus,
  ReferralUrgency
} from '../../shared/models/referral.model';
import { Mkch10Browser } from '../examinations/mkch10-browser/mkch10-browser';

@Component({
  selector: 'app-referrals',
  imports: [ReactiveFormsModule, DatePipe, Mkch10Browser],
  templateUrl: './referrals.html',
  styleUrl: './referrals.scss'
})
export class Referrals implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly referralService = inject(ReferralService);
  private readonly examinationService = inject(ExaminationService);
  private readonly patientService = inject(PatientService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly role = this.auth.role;
  readonly isDoctor = this.role() === 'DOCTOR';
  readonly isPatient = this.role() === 'PATIENT';

  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly types = signal<ExaminationType[]>([]);
  readonly clinics = signal<ReferralClinic[]>([]);
  readonly referrals = signal<ReferralItem[]>([]);
  readonly ownReferrals = signal<ReferralPatientItem[]>([]);
  readonly selectedDiagnoses = signal<DiagnosisItem[]>([]);
  readonly examinationContext = signal('');

  readonly examinationId = signal<number | null>(null);
  readonly formOpen = signal(false);
  readonly examinations = signal<ExaminationItem[]>([]);

  readonly form = this.fb.nonNullable.group({
    examinationTypeId: [0, Validators.required],
    targetClinicId: [0, Validators.required],
    reason: ['', [Validators.required, Validators.maxLength(5000)]],
    clinicalInformation: ['', Validators.maxLength(5000)],
    urgency: ['PLANNED' as ReferralUrgency, Validators.required],
    preferredDate: ['']
  });

  ngOnInit(): void {
    const routeExamId = this.route.snapshot.paramMap.get('examinationId');
    const routePatientId = this.route.snapshot.paramMap.get('patientId');
    if (routeExamId) {
      const parsed = Number(routeExamId);
      if (!Number.isNaN(parsed) && parsed > 0) {
        this.openForm(parsed);
      }
    }
    if (routePatientId) {
      const patientId = Number(routePatientId);
      if (!Number.isNaN(patientId) && patientId > 0) {
        this.formOpen.set(true);
        this.examinationContext.set('Vyberte vyšetrenie pacienta');
        this.loadPatientExaminations(patientId);
      }
    }

    if (this.isDoctor) {
      this.loadTypes();
      this.loadClinics();
      this.loadReferrals();
    } else if (this.isPatient) {
      this.loadOwnReferrals();
    }
  }

  openForm(examinationId: number): void {
    this.examinationId.set(examinationId);
    this.formOpen.set(true);
    this.error.set('');
    this.success.set('');

    this.examinationService.getExamination(examinationId).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: examination => {
        this.examinationContext.set(
          examination.patientFirstName + ' ' + examination.patientLastName
          + ' (' + examination.recordNumber + ')'
        );
        this.selectedDiagnoses.set(examination.diagnoses);
      },
      error: () => this.error.set('Kontext vyšetrenia sa nepodarilo načítať.')
    });
  }

  selectExamination(examinationId: number): void {
    if (!examinationId) {
      this.examinationId.set(null);
      this.selectedDiagnoses.set([]);
      this.examinationContext.set('Vyberte vyšetrenie pacienta');
      return;
    }
    this.openForm(examinationId);
  }

  private loadPatientExaminations(patientId: number): void {
    this.loading.set(true);
    this.patientService.getPatientExaminations(patientId).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: examinations => this.examinations.set(examinations),
      error: () => this.error.set('Vyšetrenia pacienta sa nepodarilo načítať.')
    });
  }

  addDiagnosis(item: DiagnosisItem): void {
    this.selectedDiagnoses.update(items =>
      items.some(existing => existing.id === item.id) ? items : [...items, item]
    );
  }

  removeDiagnosis(item: DiagnosisItem): void {
    this.selectedDiagnoses.update(items =>
      items.filter(existing => existing.id !== item.id)
    );
  }

  save(): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    const examId = this.examinationId();
    if (!examId) {
      this.error.set('Žiadanka musí byť vytvorená zo záznamu vyšetrenia.');
      return;
    }
    if (this.selectedDiagnoses().length === 0) {
      this.error.set('Vyberte aspoň jednu diagnózu z MKCH-10.');
      return;
    }

    const raw = this.form.getRawValue();
    this.saving.set(true);
    this.error.set('');
    this.referralService.create({
      examinationId: examId,
      examinationTypeId: raw.examinationTypeId,
      targetClinicId: raw.targetClinicId,
      reason: raw.reason.trim(),
      clinicalInformation: raw.clinicalInformation.trim() || null,
      urgency: raw.urgency,
      preferredDate: raw.preferredDate || null,
      diagnosisIds: this.selectedDiagnoses().map(item => item.id)
    }).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saving.set(false))
    ).subscribe({
      next: () => {
        this.success.set('Žiadanka bola vytvorená.');
        this.formOpen.set(false);
        this.loadReferrals();
        this.router.navigate(['/referrals']);
      },
      error: () => this.error.set('Žiadanku sa nepodarilo vytvoriť.')
    });
  }

  closeForm(): void {
    this.formOpen.set(false);
    this.router.navigate(['/referrals']);
  }

  loadTypes(): void {
    this.referralService.getTypes().pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: types => this.types.set(types),
      error: () => this.error.set('Typy vyšetrení sa nepodarilo načítať.')
    });
  }

  loadClinics(): void {
    this.referralService.getClinics().pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: clinics => this.clinics.set(clinics),
      error: () => this.error.set('Pracoviská sa nepodarilo načítať.')
    });
  }

  loadReferrals(): void {
    this.loading.set(true);
    this.referralService.getReferrals('', '', 0, 100).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: page => this.referrals.set(page.content),
      error: () => this.error.set('Žiadanky sa nepodarilo načítať.')
    });
  }

  loadOwnReferrals(): void {
    this.loading.set(true);
    this.referralService.getOwnReferrals(0, 100).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: page => this.ownReferrals.set(page.content),
      error: () => this.error.set('Vaše žiadanky sa nepodarilo načítať.')
    });
  }

  changeStatus(referral: ReferralItem, status: ReferralStatus): void {
    this.saving.set(true);
    this.referralService.updateStatus(referral.id, status).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saving.set(false))
    ).subscribe({
      next: () => {
        this.success.set('Stav žiadanky bol zmenený.');
        this.loadReferrals();
      },
      error: () => this.error.set('Stav žiadanky sa nepodarilo zmeniť.')
    });
  }

  typeLabel(type: ExaminationType): string {
    return type.category === 'SPECIALIST'
      ? 'Špecializované vyšetrenie'
      : 'Laboratórne vyšetrenie';
  }

  urgencyLabel(urgency: ReferralUrgency): string {
    if (urgency === 'URGENT') return 'Urgentná';
    if (urgency === 'FAST') return 'Rýchla';
    return 'Plánovaná';
  }

  statusLabel(status: ReferralStatus): string {
    if (status === 'COMPLETED') return 'Vybavená';
    if (status === 'CANCELLED') return 'Zrušená';
    return 'Vytvorená';
  }
}
