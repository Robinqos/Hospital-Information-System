import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Subject, debounceTime, distinctUntilChanged, of, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PrescriptionService } from '../../../core/services/prescription.service';
import { Medication, Prescription } from '../../../shared/models/prescription.model';

@Component({
  selector: 'app-prescriptions-page',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './prescriptions-page.html',
  styleUrl: './prescriptions-page.scss'
})
export class PrescriptionsPage implements OnInit {
  private readonly prescriptionService = inject(PrescriptionService);
  private readonly search$ = new Subject<string>();

  activeTab = signal<'prescriptions' | 'catalogue'>('prescriptions');
  recentPrescriptions = signal<Prescription[]>([]);
  loadingPrescriptions = signal(true);

  medications = signal<Medication[]>([]);
  searchingMeds = signal(false);
  searched = signal(false);

  constructor() {
    this.search$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      switchMap(q => {
        if (q.trim().length < 2) {
          this.searched.set(false);
          return of({ content: [], totalElements: 0 });
        }
        this.searchingMeds.set(true);
        this.searched.set(true);
        return this.prescriptionService.searchMedications(q, 0, 50);
      }),
      takeUntilDestroyed()
    ).subscribe({
      next: res => {
        this.medications.set(res.content);
        this.searchingMeds.set(false);
      },
      error: () => this.searchingMeds.set(false)
    });
  }

  ngOnInit(): void {
    this.prescriptionService.getRecentPrescriptions().subscribe({
      next: list => {
        this.recentPrescriptions.set(list);
        this.loadingPrescriptions.set(false);
      },
      error: () => this.loadingPrescriptions.set(false)
    });
  }

  onSearchMedications(query: string): void {
    this.search$.next(query);
  }
}
