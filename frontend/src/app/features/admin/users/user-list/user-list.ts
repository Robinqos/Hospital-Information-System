import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AdminUserService } from '../../../../core/services/admin-user.service';
import { AuthService } from '../../../../core/services/auth.service';

import {
  AdminUserResponse,
  AdminUserFilters
} from '../../../../shared/models/admin-user.model';

import { Role } from '../../../../shared/models/auth.model';
import { ROLE_LABELS } from '../../../../core/config/role.config';

@Component({
  selector: 'app-user-list',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './user-list.html',
  styleUrl: './user-list.scss'
})
export class UserList implements OnInit {

  private readonly adminUserService = inject(AdminUserService);
  private readonly authService = inject(AuthService);

  readonly roleLabels = ROLE_LABELS;
  readonly currentUsername = this.authService.username;

  readonly users = signal<AdminUserResponse[]>([]);
  readonly roles = signal<Role[]>([]);

  readonly loading = signal(false);
  readonly error = signal('');
  readonly rolesError = signal('');

  readonly actionError = signal('');
  readonly success = signal('');
  readonly updatingUserId = signal<number | null>(null);

  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  readonly filters = signal<AdminUserFilters>({
    search: '',
    role: '',
    enabled: null,
    page: 0,
    size: 10
  });

  private appliedFilters: AdminUserFilters = {
    ...this.filters()
  };

  ngOnInit(): void {
    this.loadUsers();
    this.loadRoles();
  }

  loadUsers(): void {
    this.loading.set(true);
    this.error.set('');

    this.adminUserService.getUsers(this.appliedFilters)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {

          if (
            this.appliedFilters.page > 0 &&
            this.appliedFilters.page >= response.page.totalPages
          ) {
            this.appliedFilters.page = Math.max(
              0,
              response.page.totalPages - 1
            );

            this.filters.update(filters => ({
              ...filters,
              page: this.appliedFilters.page
            }));

            this.loadUsers();
            return;
          }

          this.users.set(response.content);
          this.totalElements.set(response.page.totalElements);
          this.totalPages.set(response.page.totalPages);
        },
        error: () => {
          this.error.set('Používateľov sa nepodarilo načítať.');
        }
      });
  }

  loadRoles(): void {
    this.rolesError.set('');

    this.adminUserService.getRoles().subscribe({
      next: roles => {
        this.roles.set(roles);
      },
      error: () => {
        this.rolesError.set('Roly sa nepodarilo načítať.');
      }
    });
  }

  setSearch(search: string): void {
    this.filters.update(filters => ({
      ...filters,
      search
    }));
  }

  setRole(role: Role | ''): void {
    this.filters.update(filters => ({
      ...filters,
      role
    }));
  }

  setEnabled(enabled: boolean | null): void {
    this.filters.update(filters => ({
      ...filters,
      enabled
    }));
  }

  applyFilters(): void {
    this.filters.update(filters => ({
      ...filters,
      page: 0
    }));

    this.appliedFilters = { ...this.filters() };

    this.loadUsers();
  }

  resetFilters(): void {
    this.filters.set({
      search: '',
      role: '',
      enabled: null,
      page: 0,
      size: 10
    });

    this.appliedFilters = { ...this.filters() };

    this.loadUsers();
  }

  previousPage(): void {
    if (this.loading() || this.appliedFilters.page <= 0) {
      return;
    }

    this.appliedFilters.page--;

    this.filters.update(filters => ({
      ...filters,
      page: this.appliedFilters.page
    }));

    this.loadUsers();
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

    this.loadUsers();
  }

  toggleUserStatus(user: AdminUserResponse): void {

    if (this.updatingUserId() !== null || this.loading()) {
      return;
    }

    if (user.username === this.currentUsername() && user.enabled) {
      return;
    }

    const enabled = !user.enabled;

    const action = enabled
      ? 'aktivovať'
      : 'deaktivovať';

    const confirmed = window.confirm(
      `Naozaj chcete ${action} účet používateľa ${user.username}?`
    );

    if (!confirmed) {
      return;
    }

    this.updatingUserId.set(user.id);
    this.actionError.set('');
    this.success.set('');

    this.adminUserService.updateUserStatus(user.id, { enabled })
      .pipe(
        finalize(() => this.updatingUserId.set(null))
      )
      .subscribe({
        next: () => {

          this.success.set(
            enabled
              ? 'Používateľský účet bol aktivovaný.'
              : 'Používateľský účet bol deaktivovaný.'
          );

          this.loadUsers();
        },
        error: () => {
          this.actionError.set(
            'Stav používateľského účtu sa nepodarilo zmeniť.'
          );
        }
      });
  }
}
