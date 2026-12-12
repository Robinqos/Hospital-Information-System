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
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';
import { ExaminationService } from '../../core/services/examination.service';
import {
  EXAMINATION_STATUS_LABELS,
  ExaminationItem,
  ExaminationStatus
} from '../../shared/models/examination.model';
import { Mkch10Browser } from './mkch10-browser/mkch10-browser';

@Component({
  selector: 'app-examinations',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, Mkch10Browser],
  templateUrl: './examinations.html',
  styleUrl: './examinations.scss'
})
export class Examinations implements OnInit {

  private readonly authService = inject(AuthService);
  private readonly examinationService = inject(ExaminationService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly isDoctor = computed(() => this.authService.role() === 'DOCTOR');

  readonly activeTab = signal<'records' | 'catalogue'>('records');

  readonly examinations = signal<ExaminationItem[]>([]);
  readonly loading = signal<boolean>(false);
  readonly errorMessage = signal<string>('');

  readonly currentPage = signal<number>(0);
  readonly pageSize = signal<number>(10);
  readonly totalElements = signal<number>(0);
  readonly totalPages = signal<number>(0);

  readonly statusLabels = EXAMINATION_STATUS_LABELS;

  readonly filterForm = this.fb.nonNullable.group({
    search: [''],
    status: ['' as ExaminationStatus | '']
  });

  ngOnInit(): void {
    this.loadExaminations(0);
  }

  switchTab(tab: 'records' | 'catalogue'): void {
    this.activeTab.set(tab);
  }

  onSearch(): void {
    this.loadExaminations(0);
  }

  resetFilters(): void {
    this.filterForm.setValue({
      search: '',
      status: ''
    });
    this.loadExaminations(0);
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || this.loading()) {
      return;
    }
    this.loadExaminations(page);
  }

  loadExaminations(page: number = this.currentPage()): void {
    this.loading.set(true);
    this.errorMessage.set('');

    const raw = this.filterForm.getRawValue();

    this.examinationService
      .getExaminations({
        search: raw.search,
        status: raw.status,
        page,
        size: this.pageSize()
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.examinations.set(response.content);
          this.currentPage.set(response.page.number);
          this.totalElements.set(response.page.totalElements);
          this.totalPages.set(response.page.totalPages);
        },
        error: () => {
          this.errorMessage.set(
            'Nepodarilo sa načítať prehľad klinických vyšetrení.'
          );
        }
      });
  }
}
