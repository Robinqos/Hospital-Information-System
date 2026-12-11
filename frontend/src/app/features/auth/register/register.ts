import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.scss'
})
export class Register {

  private readonly authService = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal('');
  readonly showPassword = signal(false);

  readonly registerForm = this.fb.nonNullable.group({
    firstName: ['', [
      Validators.required,
      Validators.maxLength(100)
    ]],
    lastName: ['', [
      Validators.required,
      Validators.maxLength(100)
    ]],
    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(255)
    ]],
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
    confirmPassword: ['', Validators.required]
  });

  togglePassword(): void {
    this.showPassword.update(value => !value);
  }

  onSubmit(): void {

    this.errorMessage.set('');

    if (this.registerForm.invalid || this.loading()) {
      this.registerForm.markAllAsTouched();
      return;
    }

    const { confirmPassword, ...request } =
      this.registerForm.getRawValue();

    if (request.password !== confirmPassword) {
      this.errorMessage.set('Heslá sa nezhodujú.');
      return;
    }

    this.loading.set(true);

    this.authService.register(request)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: () => {
          this.router.navigate(['/login'], {
            queryParams: { registered: true }
          });
        },
        error: (error: HttpErrorResponse) => {

          if (error.status === 409) {
            this.errorMessage.set(
              'Používateľské meno už existuje.'
            );
          } else if (error.status === 400) {
            this.errorMessage.set(
              'Skontrolujte zadané registračné údaje.'
            );
          } else {
            this.errorMessage.set(
              'Registrácia zlyhala. Skúste to znova.'
            );
          }
        }
      });
  }
}
