import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { finalize } from 'rxjs';

import { AdminAuditService } from '../../../../core/services/admin-audit.service';
import { AUDIT_ACTION_LABELS } from '../../../../core/config/audit.config';

import {
  AuditAction,
  AuditLogResponse,
  AuditLogFilters
} from '../../../../shared/models/audit-log.model';

@Component({
  selector: 'app-audit-list',
  standalone: true,
  imports: [FormsModule, DatePipe],
  templateUrl: './audit-list.html',
  styleUrl: './audit-list.scss'
})
export class AuditList implements OnInit {

  private readonly adminAuditService = inject(AdminAuditService);

  readonly actionLabels = AUDIT_ACTION_LABELS;

  readonly logs = signal<AuditLogResponse[]>([]);
  readonly actions = signal<AuditAction[]>([]);

  readonly loading = signal(false);
  readonly error = signal('');
  readonly actionsError = signal('');

  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  readonly filters = signal<AuditLogFilters>({
    search: '',
    action: '',
    success: null,
    page: 0,
    size: 10
  });

  private appliedFilters: AuditLogFilters = {
    ...this.filters()
  };

  ngOnInit(): void {
    this.loadLogs();
    this.loadActions();
  }

  loadLogs(): void {

    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set('');

    this.adminAuditService.getLogs(this.appliedFilters)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.logs.set(response.content);
          this.totalElements.set(response.page.totalElements);
          this.totalPages.set(response.page.totalPages);
        },
        error: () => {
          this.error.set(
            'Auditné záznamy sa nepodarilo načítať.'
          );
        }
      });
  }

  loadActions(): void {

    this.actionsError.set('');

    this.adminAuditService.getActions().subscribe({
      next: actions => {
        this.actions.set(actions);
      },
      error: () => {
        this.actionsError.set(
          'Typy udalostí sa nepodarilo načítať.'
        );
      }
    });
  }

  setSearch(search: string): void {
    this.filters.update(filters => ({
      ...filters,
      search
    }));
  }

  setAction(action: AuditAction | ''): void {
    this.filters.update(filters => ({
      ...filters,
      action
    }));
  }

  setSuccess(success: boolean | null): void {
    this.filters.update(filters => ({
      ...filters,
      success
    }));
  }

  applyFilters(): void {

    if (this.loading()) {
      return;
    }

    this.filters.update(filters => ({
      ...filters,
      page: 0
    }));

    this.appliedFilters = { ...this.filters() };

    this.loadLogs();
  }

  resetFilters(): void {

    if (this.loading()) {
      return;
    }

    this.filters.set({
      search: '',
      action: '',
      success: null,
      page: 0,
      size: 10
    });

    this.appliedFilters = { ...this.filters() };

    this.loadLogs();
  }

  previousPage(): void {

    if (
      this.loading() ||
      this.appliedFilters.page <= 0
    ) {
      return;
    }

    this.appliedFilters.page--;

    this.filters.update(filters => ({
      ...filters,
      page: this.appliedFilters.page
    }));

    this.loadLogs();
  }

  nextPage(): void {

    if (
      this.loading() ||
      this.appliedFilters.page >= this.totalPages() - 1
    ) {
      return;
    }

    this.appliedFilters.page++;

    this.filters.update(filters => ({
      ...filters,
      page: this.appliedFilters.page
    }));

    this.loadLogs();
  }
}
