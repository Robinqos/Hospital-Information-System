import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AdminUserService } from '../../../../core/services/admin-user.service';
import { CreateUserRequest } from '../../../../shared/models/admin-user.model';
import { Role } from '../../../../shared/models/auth.model';
import { ROLE_LABELS } from '../../../../core/config/role.config';

@Component({
  selector: 'app-user-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './user-form.html',
  styleUrl: './user-form.scss'
})
export class UserForm implements OnInit {

  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly adminUserService = inject(AdminUserService);

  readonly roleLabels = ROLE_LABELS;
  readonly roles = signal<Role[]>([]);

  readonly loading = signal(false);
  readonly rolesLoading = signal(true);
  readonly error = signal('');
  readonly rolesError = signal('');
  readonly showPassword = signal(false);

  readonly form = this.fb.nonNullable.group({
    firstName: ['', [
      Validators.required,
      Validators.maxLength(100)
    ]],

    lastName: ['', [
      Validators.required,
      Validators.maxLength(100)
    ]],

    personalNumber: ['', Validators.maxLength(11)],

    birthDate: [''],

    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(255)
    ]],

    phone: ['', Validators.maxLength(30)],

    address: [''],

    username: ['', [
      Validators.required,
      Validators.minLength(3),
      Validators.maxLength(50)
    ]],

    password: ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.maxLength(72)
    ]],

    role: this.fb.nonNullable.control<Role | ''>(
      '',
      Validators.required
    ),

    enabled: [true]
  });

  ngOnInit(): void {
    this.loadRoles();
  }

  loadRoles(): void {
    this.rolesLoading.set(true);
    this.rolesError.set('');

    this.adminUserService.getRoles()
      .pipe(
        finalize(() => this.rolesLoading.set(false))
      )
      .subscribe({
        next: roles => {
          this.roles.set(roles);
        },
        error: () => {
          this.rolesError.set('Roly sa nepodarilo načítať.');
        }
      });
  }

  submit(): void {

    if (this.loading() || this.rolesLoading() || this.rolesError()) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();

    if (!values.role) {
      return;
    }

    const request: CreateUserRequest = {
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      personalNumber: this.normalizeOptional(values.personalNumber),
      birthDate: values.birthDate || null,
      email: values.email.trim(),
      phone: this.normalizeOptional(values.phone),
      address: this.normalizeOptional(values.address),
      username: values.username.trim(),
      password: values.password,
      role: values.role,
      enabled: values.enabled
    };

    this.loading.set(true);
    this.error.set('');

    this.adminUserService.createUser(request)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: () => {
          this.router.navigate(['/admin/users']);
        },
        error: err => {
          if (err.status === 409) {
            this.error.set(
              'Používateľské meno alebo rodné číslo už existuje.'
            );
          } else if (err.status === 400) {
            this.error.set('Skontrolujte zadané údaje.');
          } else {
            this.error.set('Používateľa sa nepodarilo vytvoriť.');
          }
        }
      });
  }

  togglePassword(): void {
    this.showPassword.update(value => !value);
  }

  private normalizeOptional(value: string): string | null {
    return value.trim() || null;
  }
}
