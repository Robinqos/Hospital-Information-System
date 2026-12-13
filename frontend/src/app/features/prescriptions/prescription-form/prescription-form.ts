import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subject, debounceTime, distinctUntilChanged, filter, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PrescriptionService } from '../../../core/services/prescription.service';
import { ExaminationService } from '../../../core/services/examination.service';
import { PatientService } from '../../../core/services/patient.service';
import { Medication, Prescription } from '../../../shared/models/prescription.model';
import { ExaminationItem } from '../../../shared/models/examination.model';
import { PatientSummary } from '../../../shared/models/patient.model';

interface DraftItem {
  medication: Medication;
  dosage: string;
  packageCount: number;
  instructions: string;
}

@Component({
  selector: 'app-prescription-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './prescription-form.html',
  styleUrl: './prescription-form.scss'
})
export class PrescriptionForm implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly prescriptionService = inject(PrescriptionService);
  private readonly examinationService = inject(ExaminationService);
  private readonly patientService = inject(PatientService);
  private readonly searchInput$ = new Subject<string>();

  examinationId = Number(this.route.snapshot.paramMap.get('examinationId'));
  examination = signal<ExaminationItem | null>(null);
  patient = signal<PatientSummary | null>(null);

  searchQuery = signal('');
  searchResults = signal<Medication[]>([]);
  selectedMedication = signal<Medication | null>(null);
  draftItems = signal<DraftItem[]>([]);
  prescriptions = signal<Prescription[]>([]);

  submitting = signal(false);
  errorMessage = signal<string | null>(null);
  successMessage = signal<string | null>(null);

  // Automatické upozornenie, ak názov alebo účinná látka vybraného lieku koliduje s alergiou pacienta
  hasAllergyConflict(med: Medication | null): boolean {
    if (!med) return false;
    const normalize = (s: string) =>
      s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');

    const allergies = normalize(this.patient()?.allergies ?? '');
    if (!allergies) return false;

    const nameMatch = normalize(med.name)
      .split(/[\s,;/()+-]+/)
      .some(w => w.length >= 4 && allergies.includes(w));
    const atcMatch = med.atcNameSk
      ? normalize(med.atcNameSk)
        .split(/[\s,;/()+-]+/)
        .some(w => w.length >= 4 && allergies.includes(w))
      : false;

    return nameMatch || atcMatch;
  }

  itemForm = this.fb.nonNullable.group({
    dosage: ['', [Validators.required]],
    packageCount: [1, [Validators.required, Validators.min(1), Validators.max(12)]],
    instructions: ['']
  });

  prescriptionForm = this.fb.nonNullable.group({
    validUntil: [this.defaultValidUntil(), [Validators.required]],
    note: ['']
  });

  constructor() {
    this.searchInput$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      filter(q => q.trim().length >= 2),
      switchMap(q => this.prescriptionService.searchMedications(q, 0, 25)),
      takeUntilDestroyed()
    ).subscribe({
      next: page => this.searchResults.set(page.content),
      error: () => this.errorMessage.set('Nepodarilo sa vyhľadať lieky v katalógu ŠÚKL.')
    });
  }

  ngOnInit(): void {
    if (!this.examinationId) return;

    this.examinationService.getExamination(this.examinationId).subscribe({
      next: exam => {
        this.examination.set(exam);
        if (exam.patientId) {
          this.patientService.getPatient(exam.patientId).subscribe({
            next: p => this.patient.set(p)
          });
        }
      },
      error: () => this.errorMessage.set('Nepodarilo sa načítať detail vyšetrenia.')
    });

    this.loadPrescriptions();
  }

  onSearch(value: string): void {
    this.searchQuery.set(value);
    if (value.trim().length < 2) {
      this.searchResults.set([]);
      return;
    }
    this.searchInput$.next(value);
  }

  selectMedication(med: Medication): void {
    this.selectedMedication.set(med);
    this.searchQuery.set(`${med.name}${med.supplement ? ' — ' + med.supplement : ''}`);
    this.searchResults.set([]);
    this.errorMessage.set(null);
  }

  clearSelection(): void {
    this.selectedMedication.set(null);
    this.searchQuery.set('');
    this.itemForm.reset({ dosage: '', packageCount: 1, instructions: '' });
  }

  setQuickDosage(value: string): void {
    this.itemForm.patchValue({ dosage: value });
  }

  addDraftItem(): void {
    const med = this.selectedMedication();
    if (!med || this.itemForm.invalid) return;

    if (this.draftItems().some(i => i.medication.id === med.id)) {
      this.errorMessage.set('Tento liek už je na recepte. Odstráňte ho a upravte počet balení.');
      return;
    }

    const raw = this.itemForm.getRawValue();
    this.draftItems.update(items => [
      ...items,
      {
        medication: med,
        dosage: raw.dosage.trim(),
        packageCount: raw.packageCount,
        instructions: raw.instructions.trim()
      }
    ]);
    this.clearSelection();
  }

  removeDraftItem(medicationId: number): void {
    this.draftItems.update(items => items.filter(i => i.medication.id !== medicationId));
  }

  submitPrescription(): void {
    if (this.draftItems().length === 0 || this.prescriptionForm.invalid) return;

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const val = this.prescriptionForm.getRawValue();
    this.prescriptionService.createPrescription(this.examinationId, {
      validUntil: val.validUntil,
      note: val.note.trim() || undefined,
      items: this.draftItems().map(i => ({
        medicationId: i.medication.id,
        dosage: i.dosage,
        packageCount: i.packageCount,
        instructions: i.instructions || undefined
      }))
    }).subscribe({
      next: () => {
        this.draftItems.set([]);
        this.prescriptionForm.reset({ validUntil: this.defaultValidUntil(), note: '' });
        this.submitting.set(false);
        this.successMessage.set('Recept bol úspešne vystavený a uložený do karty pacienta.');
        this.loadPrescriptions();
      },
      error: () => {
        this.submitting.set(false);
        this.errorMessage.set('Nepodarilo sa vystaviť recept. Skontrolujte zadané údaje.');
      }
    });
  }

  private loadPrescriptions(): void {
    this.prescriptionService.getByExamination(this.examinationId).subscribe({
      next: list => this.prescriptions.set(list),
      error: () => this.errorMessage.set('Nepodarilo sa načítať recepty vyšetrenia.')
    });
  }

  private defaultValidUntil(): string {
    const d = new Date();
    d.setDate(d.getDate() + 7);
    return d.toISOString().slice(0, 10);
  }
}
