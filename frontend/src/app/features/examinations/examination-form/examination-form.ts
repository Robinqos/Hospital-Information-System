import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { ExaminationService } from '../../../core/services/examination.service';
import { PatientService } from '../../../core/services/patient.service';
import { DiagnosisItem } from '../../../shared/models/diagnosis.model';
import { ExaminationStatus } from '../../../shared/models/examination.model';
import { PatientDetail } from '../../../shared/models/patient.model';
import { Mkch10Browser } from '../mkch10-browser/mkch10-browser';

@Component({
  selector: 'app-examination-form',
  imports: [ReactiveFormsModule, RouterLink, Mkch10Browser],
  templateUrl: './examination-form.html',
  styleUrl: './examination-form.scss'
})
export class ExaminationForm implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly patientService = inject(PatientService);
  private readonly examinationService = inject(ExaminationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly examinationId = signal<number | null>(null);
  readonly patientId = signal<number | null>(null);
  readonly isEditMode = computed(() => this.examinationId() !== null);

  readonly patient = signal<PatientDetail | null>(null);
  readonly selectedDiagnoses = signal<DiagnosisItem[]>([]);

  readonly loading = signal<boolean>(false);
  readonly saving = signal<boolean>(false);
  readonly errorMessage = signal<string>('');

  readonly form = this.fb.nonNullable.group({
    description: ['', [Validators.maxLength(5000)]],
    finding: ['', [Validators.maxLength(5000)]],
    status: ['OPEN' as ExaminationStatus, [Validators.required]]
  });

  ngOnInit(): void {
    const examIdParam = this.route.snapshot.paramMap.get('id');
    const patientIdParam = this.route.snapshot.paramMap.get('patientId');

    if (examIdParam) {
      const parsedExamId = Number(examIdParam);
      if (!Number.isNaN(parsedExamId) && parsedExamId > 0) {
        this.examinationId.set(parsedExamId);
        this.loadExistingExamination(parsedExamId);
        return;
      }
    }

    if (patientIdParam) {
      const parsedPatientId = Number(patientIdParam);
      if (!Number.isNaN(parsedPatientId) && parsedPatientId > 0) {
        this.patientId.set(parsedPatientId);
        this.loadPatientContext(parsedPatientId);
        return;
      }
    }

    this.errorMessage.set('Chýba kontext pacienta alebo záznamu vyšetrenia.');
  }

  addDiagnosis(item: DiagnosisItem): void {
    if (!item.selectable) {
      return;
    }

    this.selectedDiagnoses.update(current => {
      if (current.some(existing => existing.code === item.code)) {
        return current;
      }
      return [...current, item];
    });
  }

  removeDiagnosis(item: DiagnosisItem): void {
    this.selectedDiagnoses.update(current =>
      current.filter(existing => existing.code !== item.code)
    );
  }

  onSubmit(): void {
    this.errorMessage.set('');

    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const description = this.toNullable(raw.description);
    const finding = this.toNullable(raw.finding);

    if (!description && !finding) {
      this.errorMessage.set(
        'Vyplňte prosím aspoň popis ťažkostí (anamnézu) alebo objektívny nález.'
      );
      return;
    }

    const diagnosisIds = this.selectedDiagnoses().map(item => item.id);
    if (diagnosisIds.length === 0) {
      this.errorMessage.set(
        'Vyberte prosím aspoň jednu koncovú diagnózu z číselníka MKCH-10.'
      );
      return;
    }

    this.saving.set(true);

    const examId = this.examinationId();
    const patId = this.patientId();

    if (examId !== null) {
      this.examinationService
        .updateExamination(examId, {
          description,
          finding,
          status: raw.status,
          diagnosisIds
        })
        .pipe(
          takeUntilDestroyed(this.destroyRef),
          finalize(() => this.saving.set(false))
        )
        .subscribe({
          next: updated => {
            this.router.navigate(['/patients', updated.patientId]);
          },
          error: (err: HttpErrorResponse) => this.handleSaveError(err)
        });
      return;
    }

    if (patId === null) {
      this.saving.set(false);
      this.errorMessage.set('Chýba identifikátor pacienta.');
      return;
    }

    this.patientService
      .createExamination(patId, {
        description,
        finding,
        status: raw.status,
        diagnosisIds
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false))
      )
      .subscribe({
        next: created => {
          this.router.navigate(['/patients', created.patientId]);
        },
        error: (err: HttpErrorResponse) => this.handleSaveError(err)
      });
  }

  private loadPatientContext(patientId: number): void {
    this.loading.set(true);

    this.patientService
      .getPatient(patientId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: detail => this.patient.set(detail),
        error: () => {
          this.errorMessage.set('Nepodarilo sa načítať kartu pacienta.');
        }
      });
  }

  private loadExistingExamination(examinationId: number): void {
    this.loading.set(true);

    this.examinationService
      .getExamination(examinationId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: exam => {
          if (exam.status === 'CLOSED') {
            this.errorMessage.set(
              'Tento záznam o vyšetrení je už uzavretý a nie je možné ho upravovať.'
            );
          }

          this.patientId.set(exam.patientId);
          this.selectedDiagnoses.set(exam.diagnoses);
          this.form.patchValue({
            description: exam.description ?? '',
            finding: exam.finding ?? '',
            status: exam.status
          });

          this.patientService
            .getPatient(exam.patientId)
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({
              next: detail => this.patient.set(detail)
            });
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať záznam o vyšetrení.'
          );
        }
      });
  }

  private handleSaveError(err: HttpErrorResponse): void {
    if (err.status === 409) {
      this.errorMessage.set(
        'Uzavretý záznam o vyšetrení už nie je možné upravovať.'
      );
    } else if (err.status === 400) {
      this.errorMessage.set(
        'Skontrolujte vyplnené údaje a uistite sa, že vybrané diagnózy MKCH-10 sú koncové.'
      );
    } else if (err.status === 403) {
      this.errorMessage.set(
        'Nemáte oprávnenie zapisovať záznamy o vyšetrení.'
      );
    } else {
      this.errorMessage.set(
        'Uloženie záznamu o vyšetrení zlyhalo. Skúste to znova.'
      );
    }
  }

  private toNullable(value: string): string | null {
    const trimmed = value.trim();
    return trimmed.length > 0 ? trimmed : null;
  }
}
