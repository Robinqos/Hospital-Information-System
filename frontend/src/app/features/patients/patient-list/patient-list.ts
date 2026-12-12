import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { PatientService } from '../../../core/services/patient.service';
import { PatientSummary } from '../../../shared/models/patient.model';

@Component({
  selector: 'app-patient-list',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './patient-list.html',
  styleUrl: './patient-list.scss'
})
export class PatientList implements OnInit {

  private readonly patientService = inject(PatientService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly patients = signal<PatientSummary[]>([]);
  readonly loading = signal<boolean>(false);
  readonly errorMessage = signal<string>('');

  readonly currentPage = signal<number>(0);
  readonly pageSize = signal<number>(10);
  readonly totalElements = signal<number>(0);
  readonly totalPages = signal<number>(0);

  readonly searchForm = this.fb.nonNullable.group({
    search: ['']
  });

  ngOnInit(): void {
    this.loadPatients(0);
  }

  onSearch(): void {
    this.loadPatients(0);
  }

  resetSearch(): void {
    this.searchForm.setValue({ search: '' });
    this.loadPatients(0);
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || this.loading()) {
      return;
    }
    this.loadPatients(page);
  }

  loadPatients(page: number = this.currentPage()): void {
    this.loading.set(true);
    this.errorMessage.set('');

    this.patientService
      .getPatients({
        search: this.searchForm.getRawValue().search,
        page,
        size: this.pageSize()
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.patients.set(response.content);
          this.currentPage.set(response.page.number);
          this.totalElements.set(response.page.totalElements);
          this.totalPages.set(response.page.totalPages);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať register pacientov.'
          );
        }
      });
  }
}
