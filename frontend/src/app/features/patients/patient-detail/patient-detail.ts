import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';
import { PatientService } from '../../../core/services/patient.service';
import {
  EXAMINATION_STATUS_LABELS,
  ExaminationItem
} from '../../../shared/models/examination.model';
import { PatientDetail as PatientDetailModel } from '../../../shared/models/patient.model';

@Component({
  selector: 'app-patient-detail',
  imports: [RouterLink, DatePipe],
  templateUrl: './patient-detail.html',
  styleUrl: './patient-detail.scss'
})
export class PatientDetail implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly patientService = inject(PatientService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly patient = signal<PatientDetailModel | null>(null);
  readonly loadingPatient = signal<boolean>(false);
  readonly patientError = signal<string>('');

  readonly examinations = signal<ExaminationItem[]>([]);
  readonly loadingExaminations = signal<boolean>(false);
  readonly examinationsError = signal<string>('');

  readonly statusLabels = EXAMINATION_STATUS_LABELS;

  readonly isDoctor = computed(() => this.authService.role() === 'DOCTOR');
  readonly canViewExaminations = computed(() => {
    const role = this.authService.role();
    return role === 'DOCTOR' || role === 'NURSE';
  });

  ngOnInit(): void {
    const idParam = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isNaN(idParam) && idParam > 0) {
      this.loadPatient(idParam);
      if (this.canViewExaminations()) {
        this.loadExaminations(idParam);
      }
    } else {
      this.patientError.set('Neplatný identifikátor pacienta.');
    }
  }

  private loadPatient(patientId: number): void {
    this.loadingPatient.set(true);
    this.patientError.set('');

    this.patientService
      .getPatient(patientId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loadingPatient.set(false))
      )
      .subscribe({
        next: detail => this.patient.set(detail),
        error: () => {
          this.patientError.set(
            'Nepodarilo sa načítať zdravotnú kartu pacienta.'
          );
        }
      });
  }

  private loadExaminations(patientId: number): void {
    this.loadingExaminations.set(true);
    this.examinationsError.set('');

    this.patientService
      .getPatientExaminations(patientId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loadingExaminations.set(false))
      )
      .subscribe({
        next: list => this.examinations.set(list),
        error: () => {
          this.examinationsError.set(
            'Nepodarilo sa načítať históriu vyšetrení pacienta.'
          );
        }
      });
  }
}
